package uz.osonmarket.payment;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.branding.SiteLogoController;

@Service
class PaymentReceiptService {
    private static final String ACCESS = """
            FROM payment_receipts r JOIN payment_transactions t ON t.id = r.transaction_id
            JOIN payments p ON p.id = t.payment_id JOIN orders o ON o.id = p.order_id
            JOIN users viewer ON viewer.id = ?
            WHERE o.id = ? AND (viewer.role = 'ADMIN' OR o.user_id = viewer.id)
              AND ((r.document_type = 'INTERNAL_PAYMENT' AND t.kind = 'PAYMENT_CAPTURE')
                OR (r.document_type = 'INTERNAL_REFUND' AND t.kind = 'REFUND_PAYOUT'))
            """;
    private final JdbcTemplate db;
    private final PaymentProofCrypto crypto;
    private final SiteLogoController branding;

    PaymentReceiptService(JdbcTemplate db, PaymentProofCrypto crypto, SiteLogoController branding) {
        this.db = db;
        this.crypto = crypto;
        this.branding = branding;
    }

    void issue(UUID orderId, PaymentTransaction capture, PaymentPreparationDto.Balance before) {
        if (capture.kind != PaymentTransactionKind.PAYMENT_CAPTURE) throw new IllegalArgumentException("Expected payment capture");
        issue(orderId, capture, before, null, PaymentReceiptType.INTERNAL_PAYMENT);
    }

    void issueRefund(UUID orderId, PaymentTransaction refund, PaymentPreparationDto.Balance after, BigDecimal left) {
        issue(orderId, refund, after, left, PaymentReceiptType.INTERNAL_REFUND);
    }

    private void issue(UUID orderId, PaymentTransaction capture, PaymentPreparationDto.Balance before,
                       BigDecimal remaining, PaymentReceiptType type) {
        var header = db.queryForObject("""
                SELECT o.order_number, btrim(concat_ws(' ', profile.first_name, profile.last_name)), c.pan_last4,
                    o.subtotal, o.discount_total, o.shipping_total, o.fulfillment_method, o.delivery_distance_km, o.delivery_price_per_km
                FROM orders o LEFT JOIN user_profiles profile ON profile.user_id = o.user_id
                JOIN payments p ON p.order_id = o.id LEFT JOIN payment_bank_cards c ON c.id = p.bank_card_id
                WHERE o.id = ? AND p.id = ?
                """, (rs, row) -> new Header(rs.getString(1), rs.getString(2), rs.getString(3), rs.getBigDecimal(4), rs.getBigDecimal(5),
                        rs.getBigDecimal(6), rs.getString(7), rs.getBigDecimal(8), rs.getBigDecimal(9)), orderId, capture.payment.id);
        var items = db.query("""
                SELECT title_uz_snapshot, title_ru_snapshot, quantity, unit_price, line_total
                FROM order_items WHERE order_id = ? ORDER BY id
                """, (rs, row) -> new Line(rs.getString(1), rs.getString(2), rs.getInt(3),
                        rs.getBigDecimal(4), rs.getBigDecimal(5)), orderId);
        String number = (type == PaymentReceiptType.INTERNAL_REFUND ? "OM-R-" : "OM-") + capture.id;
        try {
            byte[] logo = branding.logoForDocuments();
            if (logo == null) {
                try (var fallback = new ClassPathResource("branding/llogo.png").getInputStream()) {
                    logo = fallback.readAllBytes();
                }
            }
            byte[] pdf = PaymentReceiptPdf.create(number, header, capture, before,
                    remaining, items, logo);
            db.update("""
                    INSERT INTO payment_receipts(transaction_id,receipt_number,document_type,encrypted_pdf,content_sha256,issued_at)
                    VALUES (?,?,?,?,?,?)
                    """, capture.id, number, type.name(), crypto.encryptReceipt(capture.id, pdf),
                    digest(pdf),
                    java.sql.Timestamp.from(capture.recordedAt));
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to generate payment confirmation", ex);
        }
    }

    List<Summary> list(UUID viewer, UUID orderId) {
        return db.query("""
                SELECT r.id, r.receipt_number, t.id, t.amount, t.currency
                """ + ACCESS + " ORDER BY r.issued_at DESC, r.id DESC",
                (rs, row) -> new Summary(rs.getObject(1, UUID.class), rs.getString(2), rs.getObject(3, UUID.class),
                        rs.getBigDecimal(4).toPlainString(), rs.getString(5)), viewer, orderId);
    }

    Document file(UUID viewer, UUID orderId, UUID id) {
        return db.query("SELECT r.receipt_number, t.id, r.encrypted_pdf, r.content_sha256 " + ACCESS + " AND r.id = ?",
                (rs, row) -> {
                    byte[] pdf = crypto.decryptReceipt(rs.getObject(2, UUID.class), rs.getBytes(3));
                    if (!MessageDigest.isEqual(digest(pdf), rs.getBytes(4))) throw new IllegalStateException("Invalid payment confirmation");
                    return new Document(rs.getString(1), pdf);
                }, viewer, orderId, id).stream().findFirst()
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "payment.proof.notFound"));
    }

    Preview preview(Document file, int page) throws IOException {
        try (var doc = Loader.loadPDF(file.bytes()); var png = new ByteArrayOutputStream()) {
            if (page < 0 || page >= doc.getNumberOfPages()) throw new AuthException(HttpStatus.NOT_FOUND, "payment.proof.notFound");
            ImageIO.write(new PDFRenderer(doc).renderImageWithDPI(page, 120), "PNG", png);
            return new Preview(doc.getNumberOfPages(), Base64.getEncoder().encodeToString(png.toByteArray()));
        }
    }

    private static byte[] digest(byte[] pdf) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(pdf);
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    record Header(String order, String customer, String last4, BigDecimal subtotal, BigDecimal discount, BigDecimal shipping,
                  String fulfillment, BigDecimal distance, BigDecimal rate) {}
    record Line(String uz, String ru, int quantity, BigDecimal unit, BigDecimal total) {}
    record Summary(UUID id, String number, UUID transactionId, String amount, String currency) {}
    record Document(String number, byte[] bytes) {}
    record Preview(int pages, String png) {}
}

