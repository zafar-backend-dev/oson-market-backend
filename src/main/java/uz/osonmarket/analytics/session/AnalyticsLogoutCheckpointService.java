package uz.osonmarket.analytics.session;

import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalyticsLogoutCheckpointService {

    private final JdbcTemplate jdbc;

    public AnalyticsLogoutCheckpointService(
            JdbcTemplate jdbc) {

        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean save(
            UUID authSessionId,
            UUID userId,
            UUID sessionId,
            long activeDurationMs,
            long idleDurationMs,
            long backgroundDurationMs,
            long unknownDurationMs) {

        if (authSessionId == null
                || userId == null
                || sessionId == null
                || activeDurationMs < 0
                || idleDurationMs < 0
                || backgroundDurationMs < 0
                || unknownDurationMs < 0) {

            return false;
        }

        try {

            long total = Math.addExact(
                    Math.addExact(
                            activeDurationMs,
                            idleDurationMs
                    ),
                    Math.addExact(
                            backgroundDurationMs,
                            unknownDurationMs
                    )
            );

            if (total <= 0) {
                return false;
            }

        } catch (ArithmeticException exception) {

            return false;
        }

        Boolean saved = jdbc.queryForObject(
                """
                SELECT public.analytics_save_logout_checkpoint(
                    ?, ?, ?, ?, ?, ?, ?
                )
                """,
                Boolean.class,
                authSessionId,
                userId,
                sessionId,
                activeDurationMs,
                idleDurationMs,
                backgroundDurationMs,
                unknownDurationMs
        );

        return Boolean.TRUE.equals(saved);
    }
}