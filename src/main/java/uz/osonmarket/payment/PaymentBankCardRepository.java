package uz.osonmarket.payment;

import java.util.List;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PaymentBankCardRepository extends JpaRepository<PaymentBankCard, UUID> {
    List<PaymentBankCard> findByPaymentMethod_IdAndActiveTrue(UUID paymentMethodId);

    @EntityGraph(attributePaths = "paymentMethod")
    List<PaymentBankCard> findAllByOrderByCreatedAtDescIdDesc();

    @EntityGraph(attributePaths = "paymentMethod")
    List<PaymentBankCard> findByActiveTrueAndRetiredAtIsNullOrderByCreatedAtDescIdDesc();

    boolean existsByPanHmac(byte[] panHmac);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select card from PaymentBankCard card where card.id = :id")
    Optional<PaymentBankCard> lockById(UUID id);

    @Query("""
            select card from PaymentBankCard card join fetch card.paymentMethod method
            where card.active = true and card.retiredAt is null and method.enabled = true
            and card.details.holderName is not null and card.details.country is not null
            and card.details.currency = :currency
            and (card.details.minimumAmount is null or card.details.minimumAmount <= :remaining)
            and method.code <> uz.osonmarket.payment.PaymentMethodCode.CASH
            order by method.sortOrder, card.createdAt, card.id
            """)
    List<PaymentBankCard> findAvailableCardOptions(String currency, BigDecimal remaining);
}
