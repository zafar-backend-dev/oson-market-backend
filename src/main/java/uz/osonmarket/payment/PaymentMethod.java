package uz.osonmarket.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_methods")
public class PaymentMethod {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "code", nullable = false, length = 30)
    PaymentMethodCode code;

    @Column(name = "name_uz", nullable = false, length = 100)
    String nameUz;

    @Column(name = "name_ru", nullable = false, length = 100)
    String nameRu;

    @Column(name = "is_enabled", nullable = false)
    boolean enabled;

    @Column(name = "sort_order", nullable = false)
    int sortOrder;

    @Column(name = "created_at", nullable = false)
    Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    Instant updatedAt;

    protected PaymentMethod() {
    }
}
