package uz.osonmarket.payment;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ElectronicPaymentSettingsRepository extends JpaRepository<ElectronicPaymentSettings, Short> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select settings from ElectronicPaymentSettings settings where settings.id = :id")
    Optional<ElectronicPaymentSettings> lockById(@Param("id") short id);
}
