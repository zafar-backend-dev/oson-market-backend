package uz.osonmarket.payment;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface PaymentReceiptRepository extends Repository<PaymentReceipt, UUID> {
    Optional<PaymentReceipt> findById(UUID id);

    Optional<PaymentReceipt> findByReceiptNumber(String receiptNumber);
}
