package uz.osonmarket.payment;

import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PaymentMethodRepository extends JpaRepository<PaymentMethod, UUID> {
    Optional<PaymentMethod> findByCode(PaymentMethodCode code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select method from PaymentMethod method where method.code = :code")
    Optional<PaymentMethod> lockByCode(PaymentMethodCode code);
}
