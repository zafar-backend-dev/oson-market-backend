package uz.osonmarket.payment;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface RefundStatusHistoryRepository extends Repository<RefundStatusHistory, UUID> {
    Optional<RefundStatusHistory> findById(UUID id);

    List<RefundStatusHistory> findAllByRefund_IdOrderByCreatedAtAscIdAsc(UUID refundId);
}
