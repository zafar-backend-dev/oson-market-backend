package uz.osonmarket.payment;

import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/hamyon-v2/attempts")
public class AdminHamyonV2ReconciliationController {

    private final JdbcTemplate jdbc;
    private final HamyonV2ConfigurationService configuration;

    public AdminHamyonV2ReconciliationController(
            JdbcTemplate jdbc,
            HamyonV2ConfigurationService configuration) {

        this.jdbc = jdbc;
        this.configuration = configuration;
    }

    @PostMapping("/{attemptId}/recheck")
    @Transactional
    public ResponseEntity<Result> recheck(
            @PathVariable UUID attemptId) {

        if (!configuration.enabled()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE);
        }

        jdbc.execute(
                "SELECT pg_advisory_xact_lock(20270107, 541)");

        var target = jdbc.query("""
                SELECT h.state,
                       h.provider_payment_id,
                       h.provider_status,
                       h.failure_code,
                       h.complete_received_at IS NOT NULL
                           AS complete_received
                FROM hamyon_v2_payments h
                JOIN orders o ON o.id = h.order_id
                WHERE h.id = ?
                  AND o.reviewer_test_order IS FALSE
                FOR UPDATE OF h
                """, (rs, row) -> new Target(
                    rs.getString("state"),
                    rs.getString("provider_payment_id"),
                    rs.getString("provider_status"),
                    rs.getString("failure_code"),
                    rs.getBoolean("complete_received")),
                attemptId)
                .stream()
                .findFirst()
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND));

        if ("CONFIRMED".equals(target.state())) {

            return response(
                    attemptId,
                    target.state(),
                    "ALREADY_CONFIRMED");
        }

        if (target.providerPaymentId() == null
                || "STATUS_MISMATCH".equals(
                        target.failureCode())) {

            return response(
                    attemptId,
                    target.state(),
                    "MANUAL_REVIEW_REQUIRED");
        }

        // HAMYON-CANCEL-04.4
        // Rechecking provider status cannot establish
        // independent bank transaction attribution.
        if ("BANK_ATTRIBUTION_REQUIRED".equals(
                    target.failureCode())
                || "PAID".equals(target.state())
                || "paid".equals(target.providerStatus())) {

            return response(
                    attemptId,
                    target.state(),
                    "MANUAL_REVIEW_REQUIRED");
        }

        boolean statusRetry =
                !"paid".equals(target.providerStatus())
                && switch (target.state()) {
                    case "PENDING", "EXPIRED",
                         "UNKNOWN", "REVIEW" -> true;
                    default -> false;
                };

        if (!statusRetry) {

            return response(
                    attemptId,
                    target.state(),
                    "MANUAL_REVIEW_REQUIRED");
        }

        int changed = jdbc.update("""
                UPDATE hamyon_v2_payments
                SET updated_at =
                    clock_timestamp() - interval '61 seconds'
                WHERE id = ?
                  AND state = ?
                  AND updated_at <=
                    clock_timestamp() - interval '15 seconds'
                """, attemptId, target.state());

        if (changed != 1) {

            return response(
                    attemptId,
                    target.state(),
                    "RECHECK_THROTTLED");
        }

        jdbc.update("""
                INSERT INTO hamyon_v2_events (
                    payment_id,
                    event_type,
                    previous_state,
                    new_state
                )
                VALUES (?, 'ADMIN_RECHECK_REQUESTED', ?, ?)
                """,
                attemptId,
                target.state(),
                target.state());

        return response(
                attemptId,
                target.state(),
                "RECHECK_REQUESTED");
    }

    private static ResponseEntity<Result> response(
            UUID attemptId,
            String state,
            String result) {

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new Result(
                        attemptId, state, result));
    }

    private record Target(
            String state,
            String providerPaymentId,
            String providerStatus,
            String failureCode,
            boolean completeReceived) {}

    public record Result(
            UUID attemptId,
            String state,
            String result) {}
}