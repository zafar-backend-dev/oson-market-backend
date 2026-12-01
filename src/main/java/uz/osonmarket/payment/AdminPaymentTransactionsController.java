package uz.osonmarket.payment;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/payments/transactions")
public class AdminPaymentTransactionsController {
    private static final ZoneId STORE_ZONE = ZoneId.of("Asia/Tashkent");
    private static final String CLIENT = "NULLIF(btrim(concat_ws(' ', profile.first_name, profile.last_name)), '')";
    private final NamedParameterJdbcTemplate jdbc;
    private final PaymentReportExporter reports;

    public AdminPaymentTransactionsController(NamedParameterJdbcTemplate jdbc, PaymentReportExporter reports) {
        this.jdbc = jdbc;
        this.reports = reports;
    }

    @GetMapping
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ResponseEntity<Results> list(@RequestParam(defaultValue = "APPLICATIONS") View view,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String q, @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to, @RequestParam(required = false) BigDecimal min,
            @RequestParam(required = false) BigDecimal max, @RequestParam(required = false) PaymentMethodCode method,
            @RequestParam(required = false) PaymentStatus status) {
        if (page < 0 || size < 1 || size > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Selection selection = selection(view,q,from,to,min,max,method,status);
        var parameters = selection.parameters;
        long total = jdbc.queryForObject("SELECT count(*)" + selection.joins + selection.where, parameters, Long.class);
        parameters.addValue("offset", (long) page * size).addValue("size", size);
        String fields = """
                SELECT p.id AS application_id, t.id AS transaction_id, t.kind, t.recorded_at,
                       o.order_number, p.payment_method_code, p.status, card.pan_last4,
                       COALESCE(p.card_bank_name, card.bank_name) AS bank_name,
                       COALESCE(p.prepared_at, p.submitted_at) AS created_at, p.submitted_at,
                """ + CLIENT + " AS customer, " + selection.amount + " AS amount, " + selection.currency + " AS currency";
        var rows = jdbc.query(fields + selection.joins + selection.where + " ORDER BY " + selection.date + " DESC NULLS LAST, "
                + selection.identity + " DESC LIMIT :size OFFSET :offset", parameters, AdminPaymentTransactionsController::row);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Results(rows, page, size, total));
    }

    @GetMapping("/export")
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ResponseEntity<byte[]> export(@RequestParam(defaultValue = "APPLICATIONS") View view,
            @RequestParam PaymentReportExporter.Format format,
            @RequestParam(required = false) String q, @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to, @RequestParam(required = false) BigDecimal min,
            @RequestParam(required = false) BigDecimal max, @RequestParam(required = false) PaymentMethodCode method,
            @RequestParam(required = false) PaymentStatus status, java.util.Locale locale) throws java.io.IOException {
        Selection selection = selection(view,q,from,to,min,max,method,status);
        boolean ledger = view == View.LEDGER;
        String financial = """
                SELECT COALESCE(sum(f.gross),0) AS gross, COALESCE(sum(f.refunded),0) AS refunded, count(*) AS count
                FROM payment_ledger_entries f WHERE
                """ + (ledger ? " f.id = t.id" : " f.payment_id = p.id"
                + (from == null ? "" : " AND f.recorded_at >= :fromDate")
                + (to == null ? "" : " AND f.recorded_at < :toDate"));
        var rows = jdbc.query("SELECT o.order_number, t.id AS transaction_id, p.payment_method_code, p.status, t.kind,"
                + selection.date + " AS report_at, " + selection.amount + " AS amount, " + selection.currency
                + " AS currency, financial.gross, financial.refunded, financial.count AS transaction_count "
                + selection.joins + " CROSS JOIN LATERAL (" + financial + ") financial " + selection.where
                + " ORDER BY " + selection.date + " DESC NULLS LAST," + selection.identity + " DESC",
                selection.parameters, PaymentReportExporter::entry);
        return reports.download(format, locale, view.name(), from, to, new PaymentReportExporter.Filters(
                q != null && !q.isBlank(), min, max, method, status, null), rows);
    }

    private static Selection selection(View view, String q, LocalDate from, LocalDate to, BigDecimal min,
            BigDecimal max, PaymentMethodCode method, PaymentStatus status) {
        if ((q != null && q.length() > 160) || !validAmount(min) || !validAmount(max)
                || (min != null && max != null && min.compareTo(max) > 0)
                || invalidDate(from) || invalidDate(to) || (from != null && to != null && from.isAfter(to))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        boolean ledger = view == View.LEDGER;
        String date = ledger ? "t.recorded_at" : "COALESCE(p.prepared_at, p.submitted_at)";
        String amount = ledger ? "t.amount" : "p.requested_amount";
        String currency = ledger ? "t.currency" : "p.currency";
        String identity = ledger ? "t.id" : "p.id";
        String joins = """
                 FROM payments p
                 JOIN orders o ON o.id = p.order_id
                 LEFT JOIN user_profiles profile ON profile.user_id = o.user_id
                 LEFT JOIN payment_bank_cards card ON card.id = p.bank_card_id
                """ + (ledger
                ? " JOIN payment_transactions t ON t.payment_id = p.id"
                : " LEFT JOIN payment_transactions t ON t.payment_id = p.id AND t.kind = 'PAYMENT_CAPTURE'");
        var where = new StringBuilder(" WHERE o.reviewer_test_order IS FALSE");
        var parameters = new MapSqlParameterSource();
        if (q != null && !q.isBlank()) {
            where.append(" AND (strpos(lower(p.id::text), lower(:q)) > 0"
                    + " OR strpos(lower(COALESCE(t.id::text, '')), lower(:q)) > 0"
                    + " OR strpos(lower(o.order_number), lower(:q)) > 0"
                    + " OR strpos(lower(COALESCE(" + CLIENT + ", '')), lower(:q)) > 0)");
            parameters.addValue("q", q.strip());
        }
        if (from != null) {
            where.append(" AND ").append(date).append(" >= :fromDate");
            parameters.addValue("fromDate", from.atStartOfDay(STORE_ZONE).toOffsetDateTime());
        }
        if (to != null) {
            where.append(" AND ").append(date).append(" < :toDate");
            parameters.addValue("toDate", to.plusDays(1).atStartOfDay(STORE_ZONE).toOffsetDateTime());
        }
        if (min != null) {
            where.append(" AND ").append(amount).append(" >= :minimum");
            parameters.addValue("minimum", min);
        }
        if (max != null) {
            where.append(" AND ").append(amount).append(" <= :maximum");
            parameters.addValue("maximum", max);
        }
        if (method != null) {
            where.append(" AND p.payment_method_code = :method");
            parameters.addValue("method", method.name());
        }
        if (status != null) {
            where.append(" AND p.status = :status");
            parameters.addValue("status", status.name());
        }

        return new Selection(date, amount, currency, identity, joins, where.toString(), parameters);
    }

    private record Selection(String date, String amount, String currency, String identity,
                             String joins, String where, MapSqlParameterSource parameters) {}

    private static boolean invalidDate(LocalDate date) {
        return date != null && (date.getYear() < 1 || date.getYear() > 9999);
    }

    private static boolean validAmount(BigDecimal value) {
        if (value == null) return true;
        BigDecimal normalized = value.stripTrailingZeros();
        return value.signum() >= 0 && normalized.scale() <= 2
                && (long) normalized.precision() - normalized.scale() <= 17;
    }

    private static Row row(ResultSet rs, int index) throws SQLException {
        return new Row(rs.getObject("application_id", UUID.class), rs.getObject("transaction_id", UUID.class),
                rs.getString("order_number"), rs.getString("customer"), rs.getBigDecimal("amount"), rs.getString("currency"),
                PaymentMethodCode.valueOf(rs.getString("payment_method_code")), rs.getString("bank_name"),
                rs.getString("pan_last4"), PaymentStatus.valueOf(rs.getString("status")), rs.getString("kind"),
                instant(rs, "created_at"), instant(rs, "submitted_at"), instant(rs, "recorded_at"));
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        var value = rs.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }

    public enum View { APPLICATIONS, LEDGER }

    public record Row(UUID applicationId, UUID transactionId, String orderNumber, String customer,
                      @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal amount, String currency,
                      PaymentMethodCode method, String bankName, String cardLast4, PaymentStatus status,
                      String kind, Instant createdAt, Instant submittedAt, Instant recordedAt) {}

    public record Results(List<Row> rows, int page, int size, long total) {}
}

