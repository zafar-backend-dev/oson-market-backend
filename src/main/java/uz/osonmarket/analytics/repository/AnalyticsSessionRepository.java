package uz.osonmarket.analytics.repository;

import java.util.UUID;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import uz.osonmarket.analytics.session.AnalyticsSession;
import uz.osonmarket.analytics.enums.AnalyticsChannel;
import uz.osonmarket.analytics.enums.AnalyticsLanguage;

@Repository
public class AnalyticsSessionRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsSessionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public AnalyticsSession create(
            UUID subjectId,
            UUID authSessionId,
            AnalyticsChannel channel,
            AnalyticsLanguage language) {

        UUID sessionId = UUID.randomUUID();

        jdbc.update("""
            INSERT INTO public.analytics_sessions
                (id, subject_id, auth_session_id, channel, language)
            VALUES (?, ?, ?, ?, ?)
            """,
            sessionId,
            subjectId,
            authSessionId,
            channel.name(),
            language.name()
        );

        return findOwned(sessionId, subjectId)
                .orElseThrow();
    }

    /**
     * Must be called inside a transaction after locking
     * the active authentication session and consent.
     */
    public Optional<AnalyticsSession> findLatestOpenForAuthSession(
            UUID subjectId,
            UUID authSessionId,
            AnalyticsChannel channel) {

        if (subjectId == null
                || authSessionId == null
                || channel == null) {
            return Optional.empty();
        }

        return jdbc.query("""
            SELECT id
            FROM public.analytics_sessions
            WHERE subject_id = ?
              AND auth_session_id = ?
              AND channel = ?
              AND ended_at IS NULL
            ORDER BY last_activity_at DESC,
                     started_at DESC,
                     id DESC
            LIMIT 1
            FOR UPDATE
            """,
            (rs, row) -> rs.getObject("id", UUID.class),
            subjectId,
            authSessionId,
            channel.name()
        ).stream()
         .findFirst()
         .flatMap(id -> findOwned(id, subjectId));
    }

    public Optional<AnalyticsSession> findOwned(
            UUID sessionId,
            UUID subjectId) {

        return jdbc.query("""
            SELECT id, subject_id, channel, language,
                   started_at, last_activity_at, ended_at
            FROM public.analytics_sessions
            WHERE id = ? AND subject_id = ?
            """,
            (rs, row) -> new AnalyticsSession(
                rs.getObject("id", UUID.class),
                rs.getObject("subject_id", UUID.class),
                AnalyticsChannel.valueOf(
                    rs.getString("channel")),
                AnalyticsLanguage.valueOf(
                    rs.getString("language")),
                rs.getTimestamp("started_at").toInstant(),
                rs.getTimestamp("last_activity_at").toInstant(),
                rs.getTimestamp("ended_at") == null
                    ? null
                    : rs.getTimestamp("ended_at").toInstant()
            ),
            sessionId,
            subjectId
        ).stream().findFirst();
    }

    public boolean lockActiveAuthSession(
            UUID subjectId,
            UUID authSessionId) {

        if (subjectId == null || authSessionId == null) {
            return false;
        }

        return jdbc.query("""
            SELECT r.id
            FROM public.refresh_tokens r
            JOIN public.analytics_subjects s
              ON s.user_id = r.user_id
            WHERE r.id = ?
              AND s.id = ?
              AND r.revoked_at IS NULL
              AND r.expires_at > clock_timestamp()
            FOR UPDATE OF r
            """,
            (rs, row) -> rs.getObject("id", UUID.class),
            authSessionId,
            subjectId
        ).stream().findFirst().isPresent();
    }

    public boolean lockAuthSessionOwnership(
            UUID sessionId,
            UUID subjectId,
            UUID authSessionId) {

        if (sessionId == null
                || subjectId == null
                || authSessionId == null) {
            return false;
        }

        return jdbc.query("""
            SELECT id
            FROM public.analytics_sessions
            WHERE id = ?
              AND subject_id = ?
              AND auth_session_id = ?
            FOR UPDATE
            """,
            (rs, row) -> rs.getObject("id", UUID.class),
            sessionId,
            subjectId,
            authSessionId
        ).stream().findFirst().isPresent();
    }

    public boolean lockAllowedConsent(UUID subjectId) {

        return jdbc.query("""
            SELECT analytics_allowed
            FROM public.analytics_consents
            WHERE subject_id = ?
              AND policy_version = 1
            FOR UPDATE
            """,
            (rs, row) -> rs.getBoolean("analytics_allowed"),
            subjectId
        ).stream().findFirst().orElse(false);
    }

    public boolean touch(
            UUID sessionId,
            UUID subjectId) {

        return jdbc.update("""
            UPDATE public.analytics_sessions
            SET last_activity_at = CURRENT_TIMESTAMP
            WHERE id = ?
              AND subject_id = ?
              AND ended_at IS NULL
            """, sessionId, subjectId) == 1;
    }

    public boolean saveDurations(
            UUID sessionId,
            UUID subjectId,
            long active,
            long idle,
            long background,
            long unknown) {

        if (active < 0 || idle < 0
                || background < 0 || unknown < 0) {
            return false;
        }

        final long total;

        try {
            total = Math.addExact(
                Math.addExact(active, idle),
                Math.addExact(background, unknown)
            );
        } catch (ArithmeticException exception) {
            return false;
        }

        int updated = jdbc.update("""
            UPDATE public.analytics_sessions
            SET active_duration_ms = ?,
                idle_duration_ms = ?,
                background_duration_ms = ?,
                unknown_duration_ms = ?
            WHERE id = ?
              AND subject_id = ?
              AND ended_at IS NULL
              AND active_duration_ms <= ?
              AND idle_duration_ms <= ?
              AND background_duration_ms <= ?
              AND unknown_duration_ms <= ?
              AND ? <= GREATEST(
                    0,
                    EXTRACT(EPOCH FROM (
                        clock_timestamp() - started_at
                    )) * 1000
                )
            """,
            active,
            idle,
            background,
            unknown,
            sessionId,
            subjectId,
            active,
            idle,
            background,
            unknown,
            total
        );

        if (updated == 1) {
            return true;
        }

        // An older cumulative snapshot may arrive after
        // a newer snapshot. Do not overwrite newer data.
        Boolean alreadyStored = jdbc.queryForObject("""
            SELECT EXISTS (
                SELECT 1
                FROM public.analytics_sessions
                WHERE id = ?
                  AND subject_id = ?
                  AND ended_at IS NULL
                  AND active_duration_ms >= ?
                  AND idle_duration_ms >= ?
                  AND background_duration_ms >= ?
                  AND unknown_duration_ms >= ?
            )
            """,
            Boolean.class,
            sessionId,
            subjectId,
            active,
            idle,
            background,
            unknown
        );

        return Boolean.TRUE.equals(alreadyStored);
    }

    public boolean close(
            UUID sessionId,
            UUID subjectId) {

        return jdbc.update("""
            UPDATE public.analytics_sessions
            SET ended_at = CURRENT_TIMESTAMP
            WHERE id = ?
              AND subject_id = ?
              AND ended_at IS NULL
            """, sessionId, subjectId) == 1;
    }
}