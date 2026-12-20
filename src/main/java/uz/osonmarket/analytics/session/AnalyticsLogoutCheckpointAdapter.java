package uz.osonmarket.analytics.session;

import java.util.UUID;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import com.fasterxml.jackson.databind.JsonNode;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

@Service
public class AnalyticsLogoutCheckpointAdapter {

    private final JdbcTemplate jdbc;

    private final AnalyticsLogoutCheckpointService checkpoints;

    public AnalyticsLogoutCheckpointAdapter(
            JdbcTemplate jdbc,
            AnalyticsLogoutCheckpointService checkpoints) {

        this.jdbc = jdbc;
        this.checkpoints = checkpoints;
    }

    private record Owner(
            UUID authSessionId,
            UUID userId) {
    }

    @Transactional(
            propagation = Propagation.REQUIRES_NEW,
            timeout = 2
    )
    public void capture(
            String secret,
            JsonNode body) {

        if (secret == null
                || !secret.matches("[A-Za-z0-9_-]{43}")
                || body == null
                || !body.isObject()) {
            return;
        }

        JsonNode checkpoint =
                body.get("analyticsCheckpoint");

        if (checkpoint == null
                || !checkpoint.isObject()) {
            return;
        }

        JsonNode sessionNode =
                checkpoint.get("sessionId");

        if (sessionNode == null
                || !sessionNode.isTextual()
                || sessionNode.asText().length() != 36) {
            return;
        }

        UUID sessionId;

        try {

            sessionId = UUID.fromString(
                    sessionNode.asText());

            if (!sessionId.toString().equalsIgnoreCase(
                    sessionNode.asText())) {
                return;
            }

        } catch (IllegalArgumentException exception) {
            return;
        }

        Long active = duration(
                checkpoint, "activeDurationMs");

        Long idle = duration(
                checkpoint, "idleDurationMs");

        Long background = duration(
                checkpoint, "backgroundDurationMs");

        Long unknown = duration(
                checkpoint, "unknownDurationMs");

        if (active == null
                || idle == null
                || background == null
                || unknown == null) {
            return;
        }

        String tokenHash;

        try {

            tokenHash = HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256")
                            .digest(secret.getBytes(
                                    StandardCharsets.US_ASCII))
            );

        } catch (java.security.NoSuchAlgorithmException exception) {
            return;
        }

        jdbc.execute(
                "SET LOCAL lock_timeout = '300ms'");

        jdbc.execute(
                "SET LOCAL statement_timeout = '1000ms'");

        var owners = jdbc.query("""
            SELECT id, user_id
            FROM public.refresh_tokens
            WHERE token_hash = ?
              AND revoked_at IS NULL
              AND expires_at > clock_timestamp()
            FOR UPDATE
            """,
            (rs, row) -> new Owner(
                    rs.getObject("id", UUID.class),
                    rs.getObject("user_id", UUID.class)
            ),
            tokenHash
        );

        if (owners.size() != 1) {
            return;
        }

        Owner owner = owners.get(0);

        checkpoints.save(
                owner.authSessionId(),
                owner.userId(),
                sessionId,
                active,
                idle,
                background,
                unknown
        );
    }

    private static Long duration(
            JsonNode checkpoint,
            String field) {

        JsonNode value = checkpoint.get(field);

        if (value == null
                || !value.isIntegralNumber()
                || !value.canConvertToLong()) {
            return null;
        }

        long result = value.longValue();

        return result >= 0 ? result : null;
    }
}