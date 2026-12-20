package uz.osonmarket.payment;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import uz.osonmarket.auth.api.AuthException;

@Service
public class HamyonV2OrderGuard {

    private final PaymentPreparationService preparation;
    private final OrderPaymentTermsRepository terms;

    public HamyonV2OrderGuard(
            PaymentPreparationService preparation,
            OrderPaymentTermsRepository terms) {

        this.preparation = preparation;
        this.terms = terms;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public BigDecimal validate(
            UUID userId,
            UUID orderId,
            BigDecimal requestedAmount) {

        var order = preparation.ownedOrder(
                userId, orderId, true);

        if (order.reviewerTestOrder()) {
            throw error("unavailable");
        }

        if (!PaymentPreparationService.payable(order)) {
            throw error("unavailable");
        }

        var existingTerms = terms.findById(orderId)
                .orElse(null);

        var balance = preparation.balance(
                order, existingTerms);

        if (!"UZS".equals(balance.currency())) {
            throw error("unavailable");
        }

        BigDecimal available = balance.remaining()
                .subtract(preparation.pendingAmount(orderId))
                .max(BigDecimal.ZERO);

        BigDecimal amount = requestedAmount == null
                ? available
                : requestedAmount;

        if (amount.signum() <= 0
                || amount.stripTrailingZeros().scale() > 2
                || amount.compareTo(available) > 0) {

            throw new AuthException(
                    HttpStatus.BAD_REQUEST,
                    "payment.prepare.amount");
        }

        preparation.lockTerms(order, existingTerms);

        return amount.setScale(2);
    }

    private static AuthException error(String code) {
        return new AuthException(
                HttpStatus.CONFLICT,
                "payment.prepare." + code);
    }
}