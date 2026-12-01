package uz.osonmarket.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

@Entity
@Table(name = "refund_status_history")
@Immutable
public class RefundStatusHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "refund_id", nullable = false)
    Refund refund;

    @Enumerated(EnumType.STRING)
    @Column(name = "old_status", nullable = true, length = 20)
    RefundStatus oldStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 20)
    RefundStatus newStatus;

    @Column(name = "actor_user_id", nullable = true)
    UUID actorUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "actor_role", nullable = false, length = 20)
    PaymentActorRole actorRole;

    @Column(name = "reason_code", nullable = true, length = 64)
    String reasonCode;

    @Column(name = "created_at", nullable = false)
    Instant createdAt;

    protected RefundStatusHistory() {
    }
}
