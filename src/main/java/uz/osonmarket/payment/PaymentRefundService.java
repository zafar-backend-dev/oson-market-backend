package uz.osonmarket.payment;

import uz.osonmarket.chat.OrderChatNotices;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.text.Normalizer;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.osonmarket.auth.api.AuthException;

@Service
class PaymentRefundService {
    private final JdbcTemplate db;
    private final BankCardCrypto cards;
    private final PaymentReceiptService receipts;
    private final OrderChatNotices chat;
    private final PaymentPreparationService preparation;
    private final OrderPaymentTermsRepository terms;

    PaymentRefundService(JdbcTemplate db, BankCardCrypto cards, PaymentReceiptService receipts, OrderChatNotices chat, PaymentPreparationService preparation, OrderPaymentTermsRepository terms) {
        this.db = db;
        this.cards = cards;
        this.receipts = receipts;
        this.chat = chat;
        this.preparation = preparation;
        this.terms = terms;
    }

    @Transactional
    View confirm(UUID admin, UUID captureId, UUID key, Request request) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        if (request.amount == null || request.amount.signum() <= 0
                || request.amount.stripTrailingZeros().scale() > 2
                || request.amount.compareTo(new BigDecimal("99999999999999999.99")) > 0
                || request.reason == null || request.reason.isBlank() || request.reason.length() > 500) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "payment.refund.invalid");
        }
        var capture = db.query("""
                SELECT t.payment_id, p.order_id, t.amount, t.currency, p.payment_method_code
                FROM payment_transactions t JOIN payments p ON p.id = t.payment_id
                JOIN orders o ON o.id = p.order_id
                WHERE t.id = ? AND t.kind = 'PAYMENT_CAPTURE' AND p.status = 'APPROVED'
                AND o.reviewer_test_order IS FALSE
                AND p.payment_method_code <> 'TEST'
                FOR UPDATE OF o, t
                """, (rs,n) -> new Capture(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class), rs.getBigDecimal(3),
                        rs.getString(4), PaymentMethodCode.valueOf(rs.getString(5))), captureId)
                .stream().findFirst().orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "payment.refund.missing"));
        boolean cash = capture.method == PaymentMethodCode.CASH;
        Instant payoutAt = cash ? request.cashReturnedAt : request.bankPostedAt;
        if (payoutAt == null || payoutAt.isAfter(now) || (cash
                ? !request.cashConfirmed || request.bankConfirmed || request.bankReference != null || request.bankPostedAt != null
                : !request.bankConfirmed || request.cashConfirmed || request.cashReturnedAt != null
                    || request.bankReference == null || request.bankReference.isBlank() || request.bankReference.length() > 160)) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "payment.refund.invalid");
        }
        Instant posted = payoutAt.truncatedTo(ChronoUnit.MICROS);
        byte[] reference = cash ? null : cards.bankReferenceFingerprint(Normalizer.normalize(request.bankReference, Normalizer.Form.NFKC)
                .replaceAll("(?U)\\s+", "").toUpperCase(Locale.ROOT));
        String reasonCode = cash ? "ADMIN_CASH_RETURN" : "ADMIN_BANK_RETURN";
        String reason = request.reason.strip();
        var prior = db.query("""
                SELECT r.id, r.amount, r.reason_detail, r.bank_reference_hmac, t.bank_posted_at
                FROM refunds r JOIN payment_transactions t ON t.refund_id = r.id
                WHERE r.capture_transaction_id = ? AND r.idempotency_key = ? AND t.kind = 'REFUND_PAYOUT'
                """, (rs,n) -> new Prior(rs.getObject(1, UUID.class), rs.getBigDecimal(2), rs.getString(3), rs.getBytes(4),
                        rs.getTimestamp(5).toInstant()), captureId, key).stream().findFirst();
        if (prior.isPresent()) {
            var previous = prior.get();
            if (previous.amount.compareTo(request.amount) != 0 || !reason.equals(previous.reason)
                    || !Arrays.equals(previous.reference, reference) || !posted.equals(previous.posted)) throw conflict("duplicate");
            return find(admin, capture.order, previous.id);
        }
        BigDecimal refunded = db.queryForObject("""
                SELECT COALESCE(sum(amount),0) FROM payment_transactions WHERE related_transaction_id = ?
                AND kind IN ('REFUND_PAYOUT','REVERSAL')
                """, BigDecimal.class, captureId);
        BigDecimal remaining = capture.amount.subtract(refunded).subtract(request.amount).setScale(2);
        if (remaining.signum() < 0) throw conflict("limit");
        UUID refundId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();
        try {
            db.update("""
                    INSERT INTO refunds(id,capture_transaction_id,payment_id,amount,currency,status,reason_code,
                        reason_detail,bank_reference_hmac,requested_at,confirmed_at,reviewed_by_user_id,idempotency_key)
                    VALUES(?,?,?,?,?,'CONFIRMED',?,?,?,?,?,?,?)
                    """, refundId,captureId,capture.payment,request.amount,capture.currency,reasonCode,reason,reference,
                    Timestamp.from(now),Timestamp.from(now),admin,key);
            db.update("""
                    INSERT INTO payment_transactions(id,payment_id,kind,amount,currency,related_transaction_id,refund_id,
                       confirmed_by_user_id,bank_posted_at,recorded_at,idempotency_key)
                    VALUES(?,?,'REFUND_PAYOUT',?,?,?,?,?,?,?,?)
                    """, transactionId,capture.payment,request.amount,capture.currency,captureId,refundId,admin,
                    Timestamp.from(posted),Timestamp.from(now),key);
        } catch (DuplicateKeyException error) {
            throw conflict("duplicate");
        }
        db.update("""
                INSERT INTO refund_status_history(refund_id,old_status,new_status,actor_user_id,actor_role,reason_code,created_at)
                VALUES(?,NULL,'REQUESTED',?,'ADMIN',?,?),
                      (?,'REQUESTED','CONFIRMED',?,'ADMIN',?,?)
                """, refundId,admin,reasonCode,Timestamp.from(now.minus(1, ChronoUnit.MICROS)),refundId,admin,reasonCode,Timestamp.from(now));
        var transaction = new PaymentTransaction();
        transaction.id = transactionId;
        transaction.kind = PaymentTransactionKind.REFUND_PAYOUT;
        transaction.amount = request.amount.setScale(2);
        transaction.currency = capture.currency;
        transaction.recordedAt = now;
        transaction.payment = new Payment();
        transaction.payment.id = capture.payment;
        transaction.payment.paymentMethodCode = capture.method;
        var order = db.queryForObject("""
                SELECT grand_total, currency_code, status, paid_at IS NOT NULL FROM orders WHERE id = ?
                """, (rs, row) -> new PaymentPreparationService.Order(capture.order, rs.getBigDecimal(1),
                        rs.getString(2), rs.getString(3), rs.getBoolean(4), capture.method == PaymentMethodCode.CASH), capture.order);
        var balance = preparation.balance(order, terms.findById(capture.order).orElse(null));
        receipts.issueRefund(capture.order, transaction, balance, remaining);
        chat.payment(capture.order, remaining.signum() == 0 ? OrderChatNotices.Event.FULL_REFUND : OrderChatNotices.Event.PARTIAL_REFUND,
                transaction.amount, balance, reason, now);
        return find(admin, capture.order, refundId);
    }

    Summary summary(UUID captureId) {
        return db.query("""
                SELECT t.currency, COALESCE(SUM(payout.amount) FILTER (WHERE payout.kind = 'REFUND_PAYOUT'),0),
                       GREATEST(t.amount - COALESCE(SUM(payout.amount),0),0)
                FROM payment_transactions t LEFT JOIN payment_transactions payout
                ON payout.related_transaction_id = t.id AND payout.kind IN ('REFUND_PAYOUT','REVERSAL')
                JOIN payments p ON p.id = t.payment_id
                WHERE t.id = ? AND t.kind = 'PAYMENT_CAPTURE' AND p.status = 'APPROVED' GROUP BY t.id
                """, (rs,n) -> new Summary(rs.getString(1),rs.getBigDecimal(2).toPlainString(),rs.getBigDecimal(3).toPlainString()),
                captureId).stream().findFirst().orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "payment.refund.missing"));
    }

    private View find(UUID viewer, UUID order, UUID id) {
        return list(viewer, order).stream().filter(row -> row.id.equals(id)).findFirst().orElseThrow();
    }

    List<View> list(UUID viewer, UUID order) {
        boolean reviewer = Boolean.TRUE.equals(db.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM orders o
                    JOIN users u ON u.id = o.user_id
                    WHERE o.id = ? AND u.id = ?
                      AND o.reviewer_test_order IS TRUE
                      AND u.reviewer_test_account IS TRUE
                      AND u.role = 'USER'
                )
                """, Boolean.class, order, viewer));

        if (reviewer) {
            return db.query("""
                    SELECT c.id, c.payment_id, c.amount,
                           c.currency, r.created_at, c.created_at
                    FROM reviewer_test_events c
                    JOIN reviewer_test_events r
                      ON r.payment_id = c.payment_id
                     AND r.order_id = c.order_id
                     AND r.user_id = c.user_id
                     AND r.event_type = 'REFUND_REQUESTED'
                    WHERE c.order_id = ?
                      AND c.user_id = ?
                      AND c.event_type = 'REFUND_CONFIRMED'
                    ORDER BY c.created_at DESC
                    """, (rs, n) -> new View(
                        rs.getObject(1, UUID.class),
                        rs.getObject(2, UUID.class),
                        null,
                        rs.getBigDecimal(3).toPlainString(),
                        rs.getString(4),
                        "CONFIRMED",
                        "SIMULATION - NO REAL MONEY",
                        rs.getTimestamp(5).toInstant(),
                        rs.getTimestamp(6).toInstant(),
                        List.of(
                            new History("REQUESTED",
                                rs.getTimestamp(5).toInstant()),
                            new History("CONFIRMED",
                                rs.getTimestamp(6).toInstant())
                        )), order, viewer);
        }

        return db.query("""
                SELECT r.id, r.capture_transaction_id, t.id, r.amount, r.currency, r.status, r.reason_detail,
                       r.requested_at, r.confirmed_at
                FROM refunds r JOIN payments p ON p.id = r.payment_id JOIN orders o ON o.id = p.order_id
                JOIN users u ON u.id = ? LEFT JOIN payment_transactions t ON t.refund_id = r.id
                WHERE o.id = ? AND (o.user_id = u.id OR u.role = 'ADMIN') ORDER BY r.requested_at DESC, r.id DESC
                """, (rs,n) -> new View(rs.getObject(1, UUID.class),rs.getObject(2, UUID.class),rs.getObject(3, UUID.class),
                        rs.getBigDecimal(4).toPlainString(),rs.getString(5),rs.getString(6),rs.getString(7),
                        rs.getTimestamp(8).toInstant(),rs.getTimestamp(9) == null ? null : rs.getTimestamp(9).toInstant(),List.of()),
                viewer, order).stream().map(row -> new View(row.id,row.captureId,row.transactionId,row.amount,row.currency,
                        row.status,row.reason,row.requestedAt,row.confirmedAt,db.query("""
                                SELECT new_status, created_at FROM refund_status_history WHERE refund_id = ? ORDER BY created_at,id
                                """,(rs,n) -> new History(rs.getString(1),rs.getTimestamp(2).toInstant()),row.id))).toList();
    }

    private static AuthException conflict(String code) {
        return new AuthException(HttpStatus.CONFLICT, "payment.refund." + code);
    }

    record Summary(String currency, String refunded, String remaining) {}
    record Request(BigDecimal amount, String reason, String bankReference, Instant bankPostedAt, boolean bankConfirmed, Instant cashReturnedAt, boolean cashConfirmed) {}
    record View(UUID id, UUID captureId, UUID transactionId, String amount, String currency, String status, String reason,
                Instant requestedAt, Instant confirmedAt, List<History> history) {}
    record History(String status, Instant at) {}
    private record Capture(UUID payment, UUID order, BigDecimal amount, String currency, PaymentMethodCode method) {}
    private record Prior(UUID id, BigDecimal amount, String reason, byte[] reference, Instant posted) {}
}

