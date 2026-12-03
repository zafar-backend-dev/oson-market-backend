package uz.osonmarket.payment;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    Optional<Payment> findByOrderTerms_OrderIdAndIdempotencyKey(UUID orderId, UUID idempotencyKey);

    Optional<Payment> findByIdAndOrderTerms_OrderId(UUID paymentId, UUID orderId);

    @EntityGraph(attributePaths = "bankCard")
    List<Payment> findTop20ByOrderTerms_OrderIdAndStatusAndBankCardIsNotNullOrderByPreparedAtDescIdDesc(
            UUID orderId, PaymentStatus status);

    @EntityGraph(attributePaths = "bankCard")
    List<Payment> findTop20ByOrderTerms_OrderIdAndStatusOrderByPreparedAtDescIdDesc(
            UUID orderId, PaymentStatus status);

    @EntityGraph(attributePaths = "orderTerms")
    @Query("""
            select p from Payment p where p.status in :statuses and p.submittedAt is not null
            and p.orderTerms.orderId = coalesce(:orderId, p.orderTerms.orderId)
            and p.paymentMethodCode <> uz.osonmarket.payment.PaymentMethodCode.TEST
            """)
    Page<Payment> findReviewQueue(Collection<PaymentStatus> statuses, UUID orderId, Pageable page);
}
