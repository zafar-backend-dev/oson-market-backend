package uz.osonmarket.payment;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/payments/statistics")
public class AdminPaymentStatisticsController {
    private static final ZoneId STORE_ZONE = ZoneId.of("Asia/Tashkent");
    private static final String SYSTEM = """
                CASE WHEN p.payment_method_code IN ('CASH','TEST') THEN p.payment_method_code
                     ELSE COALESCE(p.electronic_system, 'SCREENSHOT') END
                """;
    private static final String EVENTS = """
                WITH bounds AS (
                    SELECT CAST(? AS timestamptz) AS start_at, CAST(? AS timestamptz) AS end_at,
                           CAST(? AS varchar) AS selected_system
                ), all_events AS (
                    SELECT t.currency, p.payment_method_code AS method,
                           (t.recorded_at AT TIME ZONE 'Asia/Tashkent')::date AS report_day,
                           ledger.gross, ledger.refunded,
                           """ + SYSTEM + """
                           AS system,
                           1 AS transactions,
                           CASE WHEN t.kind = 'PAYMENT_CAPTURE' THEN 1 ELSE 0 END AS approved,
                           0 AS pending, 0 AS rejected,
                           o.order_number,t.id AS transaction_id,p.status,t.kind,t.recorded_at AS report_at,t.amount
                    FROM payment_transactions t JOIN payments p ON p.id = t.payment_id
                    JOIN orders o ON o.id = p.order_id
                    JOIN payment_ledger_entries ledger ON ledger.id = t.id
                    CROSS JOIN bounds b
                    WHERE o.reviewer_test_order IS FALSE AND t.recorded_at >= b.start_at AND t.recorded_at < b.end_at
                    UNION ALL
                    SELECT p.currency, p.payment_method_code,
                           (activity.at AT TIME ZONE 'Asia/Tashkent')::date,
                           0, 0, """ + SYSTEM + """
                           , 0, 0,
                           CASE WHEN p.status IN ('SUBMITTED','UNDER_REVIEW') THEN 1 ELSE 0 END,
                           CASE WHEN p.status = 'REJECTED' THEN 1 ELSE 0 END,
                           o.order_number,NULL::uuid,p.status,NULL::varchar,activity.at,p.requested_amount
                    FROM payments p JOIN orders o ON o.id = p.order_id CROSS JOIN bounds b
                    CROSS JOIN LATERAL (SELECT CASE WHEN p.status = 'REJECTED' THEN p.reviewed_at ELSE p.submitted_at END) activity(at)
                    WHERE p.status IN ('SUBMITTED','UNDER_REVIEW','REJECTED')
                      AND o.reviewer_test_order IS FALSE AND activity.at >= b.start_at AND activity.at < b.end_at
                ), events AS (
                    SELECT e.* FROM all_events e CROSS JOIN bounds b
                    WHERE b.selected_system IS NULL OR e.system = b.selected_system
                )
                """;
    private final JdbcTemplate db;
    private final PaymentReportExporter reports;

    public AdminPaymentStatisticsController(JdbcTemplate db, PaymentReportExporter reports) {
        this.db = db;
        this.reports = reports;
    }

    @GetMapping
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ResponseEntity<Statistics> statistics(@RequestParam(defaultValue = "TODAY") Period period,
            @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to,
            @RequestParam(required = false) SystemFilter system) {
        Range range = range(period,from,to);
        List<Row> rows = db.query(EVENTS + """
                , grouped AS (
                    SELECT currency, method, report_day, date_trunc('month', report_day::timestamp)::date AS report_month,
                           gross, refunded, transactions, approved, pending, rejected FROM events
                )
                SELECT currency, method, COALESCE(report_day,report_month) AS bucket,
                       CASE WHEN GROUPING(method)=0 THEN 'METHOD'
                            WHEN GROUPING(report_day)=0 THEN 'DAY'
                            WHEN GROUPING(report_month)=0 THEN 'MONTH' ELSE 'TOTAL' END AS dimension,
                       SUM(gross) AS gross, SUM(refunded) AS refunded, SUM(gross) - SUM(refunded) AS net,
                       SUM(transactions) AS transactions, SUM(approved) AS approved, SUM(pending) AS pending,
                       SUM(rejected) AS rejected
                FROM grouped
                GROUP BY GROUPING SETS ((currency), (currency,method), (currency,report_day), (currency,report_month))
                ORDER BY currency, dimension, bucket, method
                """, (rs,n) -> new Row(rs.getString("currency"), rs.getString("dimension"), rs.getString("method"),
                        rs.getObject("bucket",LocalDate.class), decimal(rs.getBigDecimal("gross")),
                        decimal(rs.getBigDecimal("refunded")), decimal(rs.getBigDecimal("net")),
                        rs.getLong("transactions"),rs.getLong("approved"),rs.getLong("pending"),rs.getLong("rejected")),
                range.start.atStartOfDay(STORE_ZONE).toOffsetDateTime(), range.end.plusDays(1).atStartOfDay(STORE_ZONE).toOffsetDateTime(), systemName(system));
        Counts counts = db.queryForObject(EVENTS + """
                , financial AS (
                    SELECT count(*) FILTER (WHERE kind = 'PAYMENT_CAPTURE' AND system = 'SCREENSHOT') AS screenshot,
                           count(*) FILTER (WHERE kind = 'PAYMENT_CAPTURE' AND system = 'HAMYON_API') AS hamyon,
                           count(*) FILTER (WHERE status = 'SUBMITTED' AND kind IS NULL) AS pending,
                           count(*) FILTER (WHERE status = 'UNDER_REVIEW' AND kind IS NULL) AS review
                    FROM events
                ), attempts AS (
                    SELECT count(*) FILTER (WHERE state IN ('WAITING','RESERVED','OPEN','CREATING')
                              AND NOT cancelled AND NOT expired AND NOT needs_review) AS pending,
                           count(*) FILTER (WHERE needs_review) AS review,
                           count(*) FILTER (WHERE expired) AS expired,
                           count(*) FILTER (WHERE cancelled) AS cancelled
                    FROM (
                        SELECT a.state, a.provider_status IS NOT DISTINCT FROM 'cancel' AS cancelled,
                               (a.state IN ('OPEN','REVIEW','EXPIRED') AND a.expires_at IS NOT NULL
                                    AND a.expires_at <= CURRENT_TIMESTAMP) AS expired,
                               (a.state IN ('REVIEW','UNKNOWN') OR (a.state = 'CREATING'
                                   AND a.created_at <= CURRENT_TIMESTAMP - interval '30 seconds')) AS needs_review
                        FROM (
                            SELECT order_id, state, provider_status,
                                   expires_at, created_at
                            FROM hamyon_payment_attempts

                            UNION ALL

                            SELECT order_id,
                                   CASE
                                       WHEN state = 'PENDING' THEN 'OPEN'
                                       WHEN state IN ('PAID','UNKNOWN','REVIEW')
                                           THEN 'REVIEW'
                                       WHEN reconciliation_required
                                           AND state = 'CANCELLED'
                                           THEN 'REVIEW'
                                       ELSE state
                                   END AS state,
                                   provider_status,
                                   expires_at,
                                   created_at
                            FROM hamyon_v2_payments
                        ) a JOIN orders o ON o.id = a.order_id CROSS JOIN bounds b
                        WHERE o.reviewer_test_order IS FALSE AND a.created_at >= b.start_at AND a.created_at < b.end_at
                          AND (b.selected_system IS NULL OR b.selected_system = 'HAMYON_API')
                    ) activity
                )
                SELECT f.screenshot, f.hamyon, f.pending + a.pending AS pending,
                       f.review + a.review AS review, a.expired, a.cancelled
                FROM financial f CROSS JOIN attempts a
                """, (rs, n) -> new Counts(rs.getLong("screenshot"), rs.getLong("hamyon"), rs.getLong("pending"),
                rs.getLong("review"), rs.getLong("expired"), rs.getLong("cancelled")),
                range.start.atStartOfDay(STORE_ZONE).toOffsetDateTime(),
                range.end.plusDays(1).atStartOfDay(STORE_ZONE).toOffsetDateTime(), systemName(system));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Statistics(range.start,range.end,rows,counts));
    }

    private static Range range(Period period, LocalDate from, LocalDate to) {
        LocalDate today = LocalDate.now(STORE_ZONE);
        LocalDate start = switch (period) {
            case TODAY -> today;
            case WEEK -> today.with(DayOfWeek.MONDAY);
            case MONTH -> today.withDayOfMonth(1);
            case YEAR -> today.withDayOfYear(1);
            case CUSTOM -> from;
        };
        LocalDate end = period == Period.CUSTOM ? to : today;
        if (start == null || end == null || end.isBefore(start) || start.getYear() < 1
                || end.getYear() > 9999) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        return new Range(start,end);
    }

    @GetMapping("/export")
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public ResponseEntity<byte[]> export(@RequestParam(defaultValue = "TODAY") Period period,
            @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to,
            @RequestParam(required = false) String currency, @RequestParam(required = false) SystemFilter system,
            @RequestParam PaymentReportExporter.Format format,
            java.util.Locale locale) throws java.io.IOException {
        Range range = range(period,from,to);
        if (currency != null && !currency.matches("[A-Z0-9]{1,8}")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        String condition = currency == null ? "" : " WHERE currency = ?";
        var parameters = new java.util.ArrayList<Object>(List.of(range.start.atStartOfDay(STORE_ZONE).toOffsetDateTime(),
                range.end.plusDays(1).atStartOfDay(STORE_ZONE).toOffsetDateTime()));
        parameters.add(systemName(system));
        if (currency != null) parameters.add(currency);
        var rows = db.query(EVENTS + """
                SELECT order_number,transaction_id,method AS payment_method_code,status,kind,report_at,
                       amount,currency,gross,refunded,transactions AS transaction_count
                FROM events
                """ + condition + " ORDER BY report_at DESC, order_number, transaction_id",
                PaymentReportExporter::entry, parameters.toArray());
        return reports.download(format, locale, period.name(), range.start, range.end,
                new PaymentReportExporter.Filters(false,null,null,null,null,currency),rows);
    }

    private record Range(LocalDate start, LocalDate end) {}

    private static String decimal(BigDecimal value) {
        return value.setScale(2).toPlainString();
    }

    private static String systemName(SystemFilter system) {
        return system == null ? null : system.name();
    }

    enum SystemFilter { SCREENSHOT, HAMYON_API, CASH }

    enum Period { TODAY, WEEK, MONTH, YEAR, CUSTOM }
    record Statistics(LocalDate from,LocalDate to,List<Row> rows,Counts counts) {}
    record Counts(long screenshot, long hamyon, long pending, long review, long expired, long cancelled) {}
    record Row(String currency,String dimension,String method,LocalDate bucket,String gross,String refunded,String net,
               long transactions,long approved,long pending,long rejected) {}
}

