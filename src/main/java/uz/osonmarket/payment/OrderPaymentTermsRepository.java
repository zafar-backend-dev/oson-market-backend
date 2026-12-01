package uz.osonmarket.payment;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderPaymentTermsRepository extends JpaRepository<OrderPaymentTerms, UUID> {
}
