package uz.osonmarket.payment;

import uz.osonmarket.analytics.consent.AnalyticsPaymentEvents;
import uz.osonmarket.analytics.repository.AnalyticsServerEventRepository.EventType;
import org.springframework.beans.factory.annotation.Autowired;

import uz.osonmarket.chat.OrderChatNotices;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.Hibernate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.context.ApplicationEventPublisher;
import uz.osonmarket.order.OrderOperationsService.OrderChangedEvent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.order.OrderOperationsService;

@Service
public class AdminPaymentReviewService {

    @Autowired
    private AnalyticsPaymentEvents analyticsPaymentEvents;
    private static final List<PaymentStatus> VISIBLE = List.of(PaymentStatus.SUBMITTED,
            PaymentStatus.UNDER_REVIEW, PaymentStatus.APPROVED, PaymentStatus.REJECTED, PaymentStatus.CANCELLED);

    private final PaymentRepository payments;
    private final PaymentProofRepository proofs;
    private final PaymentStatusHistoryRepository history;
    private final PaymentTransactionRepository transactions;
    private final PaymentPreparationService preparation;
    private final PaymentProofService proofAccess;
    private final OrderOperationsService orders;
    private final BankCardCrypto bankCardCrypto;
    private final PaymentProofCrypto proofCrypto;
    private final JdbcTemplate jdbc;
    private final EntityManager entities;
    private final PaymentReceiptService receipts;
    private final OrderChatNotices chat;
    private final ApplicationEventPublisher events;

    public AdminPaymentReviewService(PaymentRepository payments, PaymentProofRepository proofs,
            PaymentStatusHistoryRepository history, PaymentTransactionRepository transactions,
            PaymentPreparationService preparation, PaymentProofService proofAccess, OrderOperationsService orders,
            BankCardCrypto bankCardCrypto, PaymentProofCrypto proofCrypto, JdbcTemplate jdbc, EntityManager entities, ApplicationEventPublisher events, PaymentReceiptService receipts, OrderChatNotices chat) {
        this.payments = payments;
        this.proofs = proofs;
        this.history = history;
        this.transactions = transactions;
        this.preparation = preparation;
        this.proofAccess = proofAccess;
        this.orders = orders;
        this.bankCardCrypto = bankCardCrypto;
        this.proofCrypto = proofCrypto;
        this.jdbc = jdbc;
        this.entities = entities;
        this.receipts = receipts;
        this.chat = chat;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public PagedModel<AdminPaymentReviewDto.Summary> list(PaymentStatus status, UUID orderId, Pageable page) {
        if (status == PaymentStatus.DRAFT) throw error(HttpStatus.BAD_REQUEST, "status");
        var sorted = PageRequest.of(page.getPageNumber(), Math.min(100, page.getPageSize()),
                Sort.by(Sort.Direction.DESC, "submittedAt", "id"));
        return new PagedModel<>(payments.findReviewQueue(status == null ? VISIBLE : List.of(status), orderId, sorted)
                .map(AdminPaymentReviewService::summary));
    }

    @Transactional(readOnly = true)
    public AdminPaymentReviewDto.Detail detail(UUID id, UUID actor) {
        return detail(payment(id), order(id, false), actor);
    }

    @Transactional
    public AdminPaymentReviewDto.Detail review(UUID id, UUID actor) {
        var order = order(id, true);
        Payment payment = payment(id);
        if (payment.status == PaymentStatus.SUBMITTED) {
            transition(payment, PaymentStatus.UNDER_REVIEW, actor, null, Instant.now());
        } else if (payment.status != PaymentStatus.UNDER_REVIEW) {
            throw error(HttpStatus.CONFLICT, "status");
        }
        return detail(payment, order, actor);
    }

    @Transactional
    public AdminPaymentReviewDto.Detail reject(UUID id, UUID actor, String reason) {
        var order = order(id, true);
        Payment payment = payment(id);
        if (payment.status == PaymentStatus.REJECTED && reason.equals(payment.decisionNote)) {
            return detail(payment, order, actor);
        }
        requirePending(payment);
        payment.decisionNote = reason;
        payment.rejectionReasonCode = "ADMIN_REJECTED";
        Instant now = Instant.now();
        transition(payment, PaymentStatus.REJECTED, actor, payment.rejectionReasonCode, now);
        chat.payment(order.id(), OrderChatNotices.Event.REJECTED, payment.requestedAmount,
                preparation.balance(order, terms(payment)), reason, now);
        return detail(payment, order, actor);
    }

    @Transactional
    public AdminPaymentReviewDto.Detail approve(UUID id, UUID actor, UUID key, AdminPaymentReviewDto.Approve input) {
        var order = order(id, true);
        Payment payment = payment(id);
        boolean cash = payment.paymentMethodCode == PaymentMethodCode.CASH;
        String reference = clean(input.bankReference());
        String note = clean(input.verificationNote());
        Instant receivedAt = cash ? input.cashReceivedAt() : input.bankPostedAt();
        if (receivedAt == null || (cash && (!input.manualVerified() || reference != null || input.bankPostedAt() != null))
                || (!cash && input.cashReceivedAt() != null)) {
            throw error(HttpStatus.BAD_REQUEST, "verification");
        }
        Instant bankDate = receivedAt.truncatedTo(ChronoUnit.MICROS);
        if (reference == null && (!input.manualVerified() || note == null)) {
            throw error(HttpStatus.BAD_REQUEST, "verification");
        }
        if (input.amount().signum() <= 0 || input.amount().stripTrailingZeros().scale() > 2) {
            throw error(HttpStatus.BAD_REQUEST, "amount");
        }
        byte[] digest = reference == null ? null : bankCardCrypto.bankReferenceFingerprint(
                Normalizer.normalize(reference, Normalizer.Form.NFKC).replaceAll("\\s+", "").toUpperCase(Locale.ROOT));
        var previous = transactions.findByPayment_IdAndKind(payment.id, PaymentTransactionKind.PAYMENT_CAPTURE).orElse(null);
        if (previous != null) {
            if (payment.status == PaymentStatus.APPROVED && previous.idempotencyKey.equals(key)
                    && previous.confirmedByUserId.equals(actor) && previous.amount.compareTo(input.amount()) == 0
                    && Objects.equals(previous.bankPostedAt, bankDate) && Arrays.equals(previous.bankReferenceHmac, digest)
                    && Objects.equals(previous.verificationNote, note)) {
                return detail(payment, order, actor);
            }
            throw error(HttpStatus.CONFLICT, "duplicate");
        }
        requirePending(payment);
        if (bankDate.isAfter(Instant.now())) throw error(HttpStatus.BAD_REQUEST, "date");
        if (!PaymentPreparationService.payable(order)) throw error(HttpStatus.CONFLICT, "order");
        var balance = preparation.balance(order, terms(payment));
        if (input.amount().compareTo(balance.remaining()) > 0 || input.amount().compareTo(payment.requestedAmount) > 0) {
            throw error(HttpStatus.BAD_REQUEST, "amount");
        }
        if (!cash) {
            var proof = proofs.findByPayment_Id(payment.id).filter(item -> item.finalizedAt != null && item.purgedAt == null)
                    .orElseThrow(() -> error(HttpStatus.CONFLICT, "proof"));
            proofCrypto.decrypt(payment.id, proof.encryptedContent);
        }
        // Serialize cross-order checks before relying on the immutable ledger's unique indexes.
        jdbc.query("SELECT pg_advisory_xact_lock(20261214, 224)", rs -> null);
        if (transactions.findByIdempotencyKey(key).isPresent()) throw error(HttpStatus.CONFLICT, "duplicate");
        if (digest != null && Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM payment_transactions
                WHERE destination_account_id = ? AND bank_reference_hmac = ?)
                """, Boolean.class, payment.destinationAccountId, digest))) {
            throw error(HttpStatus.CONFLICT, "reference");
        }
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        PaymentTransaction capture = new PaymentTransaction();
        capture.payment = payment;
        capture.kind = PaymentTransactionKind.PAYMENT_CAPTURE;
        capture.amount = input.amount().setScale(2);
        capture.currency = payment.currency;
        capture.destinationAccountId = payment.destinationAccountId;
        capture.bankReferenceHmac = digest;
        capture.encryptedBankReference = reference == null ? null : proofCrypto.encrypt(payment.id,
                reference.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        capture.verificationNote = note;
        capture.confirmedByUserId = actor;
        capture.bankPostedAt = bankDate;
        capture.recordedAt = now;
        capture.idempotencyKey = key;
        entities.persist(capture);
        transition(payment, PaymentStatus.APPROVED, actor,
                cash ? "CASH_RECEIVED" : digest == null ? "MANUAL_BANK_VERIFICATION" : "BANK_REFERENCE_VERIFIED", now);
        receipts.issue(order.id(), capture, balance);
        boolean full = capture.amount.compareTo(balance.remaining()) == 0;
        chat.payment(order.id(), full ? OrderChatNotices.Event.FULL_PAYMENT : OrderChatNotices.Event.PARTIAL_PAYMENT,
                capture.amount, preparation.balance(order, terms(payment)), null, now);
        if (full) {
            orders.recordCapturedPayment(order.id(), actor, cash);
            return detail(payment, order(id, false), actor);
        }
        return detail(payment, order, actor);
    }

    private PaymentPreparationService.Order order(UUID paymentId, boolean lock) {
        String sql = """
                SELECT o.id, o.grand_total, o.currency_code, o.status, o.paid_at IS NOT NULL AS paid,
                       EXISTS (SELECT 1 FROM payments c WHERE c.order_id = o.id AND c.payment_method_code = 'CASH') AS cash
                FROM orders o JOIN payments p ON p.order_id = o.id
                WHERE p.id = ? AND p.submitted_at IS NOT NULL AND o.reviewer_test_order IS FALSE
                """;
        return jdbc.query(lock ? sql + " FOR UPDATE OF o" : sql, (rs, row) ->
                new PaymentPreparationService.Order(rs.getObject("id", UUID.class), rs.getBigDecimal("grand_total"),
                        rs.getString("currency_code"), rs.getString("status"), rs.getBoolean("paid"), rs.getBoolean("cash")), paymentId)
                .stream().findFirst().orElseThrow(() -> error(HttpStatus.NOT_FOUND, "notFound"));
    }

    private Payment payment(UUID id) {
        return payments.findById(id).filter(p -> p.submittedAt != null && VISIBLE.contains(p.status))
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "notFound"));
    }

    private static void requirePending(Payment payment) {
        if (payment.status != PaymentStatus.SUBMITTED && payment.status != PaymentStatus.UNDER_REVIEW) {
            throw error(HttpStatus.CONFLICT, "status");
        }
    }

    private void transition(Payment payment, PaymentStatus next, UUID actor, String reason, Instant now) {
        PaymentStatusHistory entry = new PaymentStatusHistory();
        entry.payment = payment;
        entry.oldStatus = payment.status;
        entry.newStatus = next;
        entry.actorUserId = actor;
        entry.actorRole = PaymentActorRole.ADMIN;
        entry.reasonCode = reason;
        entry.createdAt = now;
        payment.status = next;
        payment.reviewedByUserId = actor;
        payment.reviewedAt = now;
        entities.persist(entry);
        entities.flush();
        UUID orderId = terms(payment).orderId;
        UUID owner = jdbc.queryForObject("SELECT user_id FROM orders WHERE id = ?", UUID.class, orderId);
        events.publishEvent(new OrderChangedEvent(owner, orderId));

        if (analyticsPaymentEvents != null
                && owner != null
                && entry.oldStatus != next) {

            EventType analyticsType = switch (next) {
                case APPROVED -> EventType.PAYMENT_SUCCEEDED;
                case REJECTED -> EventType.PAYMENT_FAILED;
                default -> null;
            };

            if (analyticsType != null) {
                analyticsPaymentEvents.afterCommit(
                        owner,
                        payment.id,
                        analyticsType,
                        now,
                        false);
            }
        }
    }

    private AdminPaymentReviewDto.Detail detail(Payment payment, PaymentPreparationService.Order order, UUID actor) {
        var proof = proofs.findByPayment_Id(payment.id).filter(p -> p.purgedAt == null)
                .map(p -> proofAccess.metadata(actor, order.id(), payment.id)).orElse(null);
        var capture = transactions.findByPayment_IdAndKind(payment.id, PaymentTransactionKind.PAYMENT_CAPTURE)
                .map(t -> new AdminPaymentReviewDto.Capture(t.id, t.amount, t.bankPostedAt,
                        t.confirmedByUserId, t.bankReferenceHmac != null, t.verificationNote)).orElse(null);
        var timeline = history.findAllByPayment_IdOrderByCreatedAtAscIdAsc(payment.id).stream()
                .map(h -> new AdminPaymentReviewDto.History(h.oldStatus, h.newStatus, h.actorUserId, h.createdAt)).toList();
        String reviewer = payment.reviewedByUserId == null ? null : jdbc.query("""
                SELECT COALESCE(NULLIF(btrim(concat_ws(' ', p.first_name, p.last_name)), ''), u.username)
                FROM users u LEFT JOIN user_profiles p ON p.user_id = u.id WHERE u.id = ?
                """, (rs, row) -> rs.getString(1), payment.reviewedByUserId).stream().findFirst().orElse(null);
        return new AdminPaymentReviewDto.Detail(summary(payment), payment.reviewedByUserId, reviewer, payment.reviewedAt,
                payment.decisionNote, preparation.balance(order, terms(payment)), proof, capture, timeline);
    }

    private static AdminPaymentReviewDto.Summary summary(Payment p) {
        return new AdminPaymentReviewDto.Summary(p.id, terms(p).orderId, p.status, p.paymentMethodCode,
                p.currency, p.requestedAmount, p.submittedAt);
    }

    private static OrderPaymentTerms terms(Payment p) {
        return Hibernate.unproxy(p.orderTerms, OrderPaymentTerms.class);
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static AuthException error(HttpStatus status, String code) {
        return new AuthException(status, "payment.review." + code);
    }
}
