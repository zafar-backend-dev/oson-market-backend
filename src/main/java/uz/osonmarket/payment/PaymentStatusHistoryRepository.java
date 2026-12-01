package uz.osonmarket.payment;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface PaymentStatusHistoryRepository extends Repository<PaymentStatusHistory, UUID> {
    Optional<PaymentStatusHistory> findById(UUID id);

    List<PaymentStatusHistory> findAllByPayment_IdOrderByCreatedAtAscIdAsc(UUID paymentId);
}
