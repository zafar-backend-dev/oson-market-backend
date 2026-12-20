package uz.osonmarket.payment;

import uz.osonmarket.analytics.consent.AnalyticsPaymentEvents;
import uz.osonmarket.analytics.repository.AnalyticsServerEventRepository.EventType;
import org.springframework.beans.factory.annotation.Autowired;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.hibernate.Hibernate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.chat.OrderChatNotices;
import uz.osonmarket.order.OrderOperationsService;
import uz.osonmarket.order.OrderOperationsService.OrderChangedEvent;

@Service
public class HamyonV2SettlementService {

    @Autowired
    private AnalyticsPaymentEvents analyticsPaymentEvents;

    private final HamyonV2SettlementGuard guard;
    private final HamyonV2ConfigurationService configuration;
    private final PaymentPreparationService preparation;
    private final OrderPaymentTermsRepository terms;
    private final EntityManager entities;
    private final JdbcTemplate jdbc;
    private final PaymentReceiptService receipts;
    private final OrderChatNotices chat;
    private final OrderOperationsService orders;
    private final ApplicationEventPublisher events;

    public HamyonV2SettlementService(
            HamyonV2SettlementGuard guard,
            HamyonV2ConfigurationService configuration,
            PaymentPreparationService preparation,
            OrderPaymentTermsRepository terms,
            EntityManager entities,
            JdbcTemplate jdbc,
            PaymentReceiptService receipts,
            OrderChatNotices chat,
            OrderOperationsService orders,
            ApplicationEventPublisher events) {

        this.guard = guard;
        this.configuration = configuration;
        this.preparation = preparation;
        this.terms = terms;
        this.entities = entities;
        this.jdbc = jdbc;
        this.receipts = receipts;
        this.chat = chat;
        this.orders = orders;
        this.events = events;
    }

    @Transactional
    public boolean settle(UUID attemptId) {

        if (!configuration.enabled()) {
            return false;
        }

        var verified = guard.lockVerified(attemptId)
                .orElse(null);

        if (verified == null) {
            return false;
        }

        // HAMYON-CANCEL-04.1:
        // Provider status and callback do not independently
        // establish the identity of the actual bank transfer.
        // Fail closed until bank attribution is implemented.
        if (!hasIndependentBankAttribution(verified)) {
            review(attemptId, "BANK_ATTRIBUTION_REQUIRED");
            return false;
        }

        var order = preparation.ownedOrder(
                verified.userId(),
                verified.orderId(),
                true);

        if (order.reviewerTestOrder()
                || !PaymentPreparationService.payable(order)) {

            review(attemptId, "ORDER_NOT_PAYABLE");
            return false;
        }

        var lockedTerms = terms.findById(
                verified.orderId()).orElse(null);

        if (lockedTerms == null) {
            review(attemptId, "TERMS_MISSING");
            return false;
        }

        var balance = preparation.balance(
                order, lockedTerms);

        var available = balance.remaining().subtract(
                preparation.pendingAmount(order.id()));

        if (!verified.currency().equals(balance.currency())
                || verified.amount().signum() <= 0
                || verified.amount().compareTo(available) > 0) {

            review(attemptId, "BALANCE_MISMATCH");
            return false;
        }

        PaymentBankCard card = entities.find(
                PaymentBankCard.class,
                verified.cardId(),
                jakarta.persistence.LockModeType.PESSIMISTIC_READ);

        if (card == null
                || card.details == null
                || !card.details.complete()
                || !verified.destinationAccountId().equals(
                        card.destinationAccountId)
                || !verified.currency().equals(
                        card.details.currency)) {

            review(attemptId, "CARD_MISMATCH");
            return false;
        }

        var method = Hibernate.unproxy(
                card.paymentMethod, PaymentMethod.class);

        if (method.code != PaymentMethodCode.UZCARD
                && method.code != PaymentMethodCode.HUMO) {

            review(attemptId, "METHOD_MISMATCH");
            return false;
        }

        jdbc.execute(
                "SELECT pg_advisory_xact_lock(20261214, 224)");

        Instant now = Instant.now()
                .truncatedTo(ChronoUnit.MICROS);

        Payment payment = new Payment();

        payment.hamyonAttemptId = attemptId;
        payment.orderTerms = lockedTerms;
        payment.paymentMethod = method;
        payment.paymentMethodCode = method.code;
        payment.electronicSystem =
                ElectronicPaymentSystem.HAMYON_API;

        payment.bankCard = card;
        payment.destinationAccountId =
                verified.destinationAccountId();

        payment.cardDetails = card.details.snapshot();
        payment.cardBankName = card.bankName;
        payment.cardLabelSnapshot = card.cardLabel;

        payment.requestedAmount = verified.amount();
        payment.currency = verified.currency();
        payment.idempotencyKey = attemptId;

        payment.status = PaymentStatus.SUBMITTED;
        payment.preparedAt = now;
        payment.submittedAt = now;

        entities.persist(payment);
        entities.flush();

        history(payment, null,
                PaymentStatus.SUBMITTED,
                "HAMYON_PROVIDER_VERIFIED", now);

        int ready = jdbc.update("""
                UPDATE hamyon_v2_payments
                SET reconciliation_required = FALSE,
                    failure_code = NULL,
                    updated_at = clock_timestamp()
                WHERE id = ?
                  AND state = 'PAID'
                  AND provider_status = 'paid'
                """, attemptId);

        if (ready != 1) {
            throw new IllegalStateException(
                    "Hamyon settlement state changed");
        }

        PaymentTransaction capture =
                new PaymentTransaction();

        capture.payment = payment;
        capture.kind =
                PaymentTransactionKind.PAYMENT_CAPTURE;

        capture.confirmationSource =
                PaymentConfirmationSource.HAMYON_API;

        capture.hamyonAttemptId = attemptId;
        capture.amount = verified.amount().setScale(2);
        capture.currency = verified.currency();

        capture.destinationAccountId =
                verified.destinationAccountId();

        capture.confirmedByUserId = null;
        capture.bankReferenceHmac = null;
        capture.encryptedBankReference = null;

        capture.verificationNote =
                "Verified by HamyonAPI status endpoint";

        capture.bankPostedAt = verified.paidAt();
        capture.recordedAt = now;
        capture.idempotencyKey = attemptId;

        entities.persist(capture);
        entities.flush();

        payment.status = PaymentStatus.APPROVED;
        payment.reviewedAt = now;
        payment.reviewedByUserId = null;

        history(payment,
                PaymentStatus.SUBMITTED,
                PaymentStatus.APPROVED,
                "HAMYON_AUTO_CONFIRMED", now);

        entities.flush();

        receipts.issue(order.id(), capture, balance);

        boolean full = capture.amount.compareTo(
                balance.remaining()) == 0;

        chat.payment(
                order.id(),
                full
                    ? OrderChatNotices.Event.FULL_PAYMENT
                    : OrderChatNotices.Event.PARTIAL_PAYMENT,
                capture.amount,
                preparation.balance(order, lockedTerms),
                null,
                now);

        if (full) {
            orders.recordCapturedPayment(
                    order.id(), null, false);
        }

        int confirmed = jdbc.update("""
                UPDATE hamyon_v2_payments
                SET state = 'CONFIRMED',
                    confirmed_at = clock_timestamp(),
                    reconciliation_required = FALSE,
                    failure_code = NULL,
                    updated_at = clock_timestamp()
                WHERE id = ?
                  AND state = 'PAID'
                """, attemptId);

        if (confirmed != 1) {
            throw new IllegalStateException(
                    "Hamyon confirmation failed");
        }

        jdbc.update("""
                INSERT INTO hamyon_v2_events (
                    payment_id,
                    event_type,
                    previous_state,
                    new_state
                )
                VALUES (
                    ?, 'FINANCIAL_CAPTURE',
                    'PAID', 'CONFIRMED'
                )
                """, attemptId);

        events.publishEvent(
                new OrderChangedEvent(
                        verified.userId(),
                        verified.orderId()));

        jdbc.queryForObject(
                "SELECT advance_hamyon_v2_queue()",
                Integer.class);

        if (analyticsPaymentEvents != null) {
            analyticsPaymentEvents.afterCommit(
                    verified.userId(),
                    attemptId,
                    EventType.PAYMENT_SUCCEEDED,
                    now,
                    order.reviewerTestOrder());
        }

        return true;
    }

    /**
     * Provider payment ID is not a unique bank transaction
     * reference. No trusted bank attribution integration
     * is currently available.
     *
     * Automatic financial capture must remain disabled
     * until independent attribution is implemented.
     */
    private boolean hasIndependentBankAttribution(
            HamyonV2SettlementGuard.VerifiedPayment verified) {

        return false;
    }

    private void history(
            Payment payment,
            PaymentStatus previous,
            PaymentStatus next,
            String reason,
            Instant now) {

        PaymentStatusHistory entry =
                new PaymentStatusHistory();

        entry.payment = payment;
        entry.oldStatus = previous;
        entry.newStatus = next;
        entry.actorUserId = null;
        entry.actorRole = PaymentActorRole.SYSTEM;
        entry.reasonCode = reason;
        entry.createdAt = now;

        entities.persist(entry);
    }

    private void review(UUID attemptId, String reason) {

        jdbc.update("""
                UPDATE hamyon_v2_payments
                SET state = 'REVIEW',
                    reconciliation_required = TRUE,
                    failure_code = ?,
                    updated_at = clock_timestamp()
                WHERE id = ?
                  AND state = 'PAID'
                """, reason, attemptId);

        jdbc.update("""
                INSERT INTO hamyon_v2_events (
                    payment_id,
                    event_type,
                    previous_state,
                    new_state
                )
                VALUES (
                    ?, 'SETTLEMENT_REVIEW',
                    'PAID', 'REVIEW'
                )
                """, attemptId);
    }
}