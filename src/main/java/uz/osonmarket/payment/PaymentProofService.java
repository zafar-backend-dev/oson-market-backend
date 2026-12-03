package uz.osonmarket.payment;

import uz.osonmarket.chat.OrderChatNotices;

import jakarta.persistence.EntityManager;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.context.ApplicationEventPublisher;
import uz.osonmarket.order.OrderOperationsService.OrderChangedEvent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import uz.osonmarket.auth.api.AuthException;

@Service
public class PaymentProofService {
    private final PaymentPreparationService preparation;
    private final PaymentProofRepository proofs;
    private final PaymentRepository payments;
    private final PaymentProofCrypto crypto;
    private final JdbcTemplate jdbc;
    private final uz.osonmarket.order.OrderOperationsService orderOperations;
    private final EntityManager entities;
    private final ApplicationEventPublisher events;
    private final OrderChatNotices chat;

    public PaymentProofService(PaymentPreparationService preparation, PaymentProofRepository proofs,
                               PaymentRepository payments, PaymentProofCrypto crypto,
                               JdbcTemplate jdbc, EntityManager entities, ApplicationEventPublisher events, OrderChatNotices chat,
                                uz.osonmarket.order.OrderOperationsService orderOperations) {
        this.preparation = preparation;
        this.proofs = proofs;
        this.payments = payments;
        this.crypto = crypto;
        this.jdbc = jdbc;
        this.orderOperations = orderOperations;
        this.entities = entities;
        this.events = events;
        this.chat = chat;
    }

    @Transactional
    public PaymentProofDto.Upload upload(UUID owner, UUID orderId, UUID paymentId, MultipartFile file) {
        preparation.ownedOrder(owner, orderId, true);
        Payment payment = payment(orderId, paymentId);
        if (payment.status != PaymentStatus.DRAFT) throw conflict("status");

        if (payment.paymentMethodCode == PaymentMethodCode.TEST
                && testApproved(paymentId)) {
            throw conflict("status");
        }

        PaymentProofImage image = PaymentProofImage.read(file);
        PaymentProof old = proofs.findByPayment_Id(paymentId).orElse(null);
        if (old != null && old.purgedAt == null && MessageDigest.isEqual(old.contentSha256, image.sha256())) {
            return new PaymentProofDto.Upload(old.id, payment.status);
        }
        if (old != null) {
            proofs.delete(old);
            proofs.flush();
        }

        PaymentProof proof = new PaymentProof();
        proof.payment = payment;
        proof.encryptedContent = crypto.encrypt(paymentId, image.bytes());
        proof.contentSha256 = image.sha256();
        proof.mimeType = image.mimeType();
        proof.sizeBytes = image.bytes().length;
        proof.uploadedAt = Instant.now();
        return new PaymentProofDto.Upload(proofs.saveAndFlush(proof).id, payment.status);
    }

    @Transactional
    public PaymentProofDto.Submission submit(UUID owner, UUID orderId, UUID paymentId, UUID proofId) {
        var order = preparation.ownedOrder(owner, orderId, true);
        Payment payment = payment(orderId, paymentId);
        PaymentProof proof = proof(paymentId);
        if (!proof.id.equals(proofId)) throw conflict("changed");

        if (order.reviewerTestOrder()
                && payment.paymentMethodCode == PaymentMethodCode.TEST
                && testApproved(paymentId)
                && proof.finalizedAt != null) {
            return new PaymentProofDto.Submission(
                    payment.id, proof.id,
                    PaymentStatus.APPROVED, proof.finalizedAt);
        }
        if (payment.status == PaymentStatus.SUBMITTED && proof.finalizedAt != null) {
            return new PaymentProofDto.Submission(payment.id, proof.id, payment.status, payment.submittedAt);
        }
        if (payment.status != PaymentStatus.DRAFT) throw conflict("status");
        preparation.checkSubmission(order, payment);
        crypto.decrypt(paymentId, proof.encryptedContent);

        if (order.reviewerTestOrder()) {
            if (payment.paymentMethodCode != PaymentMethodCode.TEST) {
                throw conflict("status");
            }

            Instant testNow = Instant.now().truncatedTo(ChronoUnit.MICROS);

            for (String eventType : new String[]{
                    "PAYMENT_REVIEW", "PAYMENT_APPROVED"}) {
                jdbc.update(
                    "INSERT INTO reviewer_test_events " +
                    "(user_id, order_id, payment_id, event_type, amount, currency, note) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?) " +
                    "ON CONFLICT DO NOTHING",
                    owner, orderId, paymentId, eventType,
                    payment.requestedAmount, payment.currency,
                    "SIMULATION - NO REAL MONEY"
                );
            }

            proof.finalizedAt = testNow;
            entities.flush();
            orderOperations.advanceReviewerOrder(orderId);

            return new PaymentProofDto.Submission(
                    payment.id, proof.id,
                    PaymentStatus.APPROVED, testNow);
        }

        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        proof.finalizedAt = now;
        payment.status = PaymentStatus.SUBMITTED;
        payment.submittedAt = now;

        PaymentStatusHistory history = new PaymentStatusHistory();
        history.payment = payment;
        history.oldStatus = PaymentStatus.DRAFT;
        history.newStatus = PaymentStatus.SUBMITTED;
        history.actorUserId = owner;
        history.actorRole = PaymentActorRole.USER;
        history.createdAt = now;
        entities.persist(history);
        entities.flush();
        events.publishEvent(new OrderChangedEvent(owner, orderId));
        chat.payment(orderId, OrderChatNotices.Event.SUBMITTED, payment.requestedAmount,
                preparation.balance(order, org.hibernate.Hibernate.unproxy(payment.orderTerms, OrderPaymentTerms.class)), null, now);
        return new PaymentProofDto.Submission(payment.id, proof.id, payment.status, now);
    }

    @Transactional(readOnly = true)
    public PaymentProofDto.Metadata metadata(UUID requester, UUID orderId, UUID paymentId) {
        boolean admin = viewer(requester, orderId, paymentId);
        PaymentProof proof = proof(paymentId);
        Boolean duplicate = admin ? proofs.existsByContentSha256AndIdNot(proof.contentSha256, proof.id) : null;
        return new PaymentProofDto.Metadata(proof.id, proof.mimeType, proof.sizeBytes, proof.uploadedAt,
                proof.finalizedAt, duplicate);
    }

    @Transactional(readOnly = true)
    public Image content(UUID requester, UUID orderId, UUID paymentId) {
        viewer(requester, orderId, paymentId);
        PaymentProof proof = proof(paymentId);
        return new Image(proof.mimeType, crypto.decrypt(paymentId, proof.encryptedContent));
    }

    private boolean viewer(UUID requester, UUID orderId, UUID paymentId) {
        return jdbc.query("""
                SELECT requester.role = 'ADMIN' AS admin
                FROM payments p JOIN orders o ON o.id = p.order_id
                JOIN users requester ON requester.id = ?
                WHERE o.id = ? AND p.id = ?
                    AND (requester.role = 'ADMIN' OR o.user_id = requester.id)
                """, (rs, row) -> rs.getBoolean("admin"), requester, orderId, paymentId)
                .stream().findFirst().orElseThrow(PaymentProofService::notFound);
    }

    private boolean testApproved(UUID paymentId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM reviewer_test_events " +
                "WHERE payment_id = ? AND event_type = 'PAYMENT_APPROVED')",
                Boolean.class, paymentId));
    }

    private Payment payment(UUID orderId, UUID paymentId) {
        return payments.findByIdAndOrderTerms_OrderId(paymentId, orderId)
                .orElseThrow(PaymentProofService::notFound);
    }

    private PaymentProof proof(UUID paymentId) {
        return proofs.findByPayment_Id(paymentId).filter(item -> item.purgedAt == null)
                .orElseThrow(PaymentProofService::notFound);
    }

    private static AuthException notFound() {
        return new AuthException(HttpStatus.NOT_FOUND, "payment.proof.notFound");
    }

    private static AuthException conflict(String code) {
        return new AuthException(HttpStatus.CONFLICT, "payment.proof." + code);
    }

    record Image(String mimeType, byte[] bytes) {}
}
