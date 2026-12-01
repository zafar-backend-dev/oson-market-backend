package uz.osonmarket.payment;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface PaymentTransactionRepository extends Repository<PaymentTransaction, UUID> {
    Optional<PaymentTransaction> findById(UUID id);

    Optional<PaymentTransaction> findByIdempotencyKey(UUID idempotencyKey);

    Optional<PaymentTransaction> findByPayment_IdAndKind(UUID paymentId, PaymentTransactionKind kind);

    List<PaymentTransaction> findAllByPayment_IdOrderByRecordedAtAscIdAsc(UUID paymentId);
}
