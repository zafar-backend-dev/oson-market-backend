package uz.osonmarket.payment;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentProofRepository extends JpaRepository<PaymentProof, UUID> {
    Optional<PaymentProof> findByPayment_Id(UUID paymentId);

    boolean existsByContentSha256AndIdNot(byte[] contentSha256, UUID id);
}
