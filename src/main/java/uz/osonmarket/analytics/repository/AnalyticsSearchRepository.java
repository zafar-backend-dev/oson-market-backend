package uz.osonmarket.analytics.repository;

import java.util.UUID;
import java.util.Optional;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import uz.osonmarket.analytics.search.AnalyticsSearch;
import uz.osonmarket.analytics.enums.AnalyticsSearchStatus;

@Repository
public class AnalyticsSearchRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsSearchRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean initialize(
            UUID searchId,
            UUID sessionId,
            Instant occurredAt) {

        jdbc.update("""
            INSERT INTO public.analytics_searches (
                id,
                session_id,
                language,
                started_at,
                status
            )
            SELECT ?, s.id, s.language, ?, 'STARTED'
            FROM public.analytics_sessions s
            WHERE s.id = ?
              AND s.ended_at IS NULL
            ON CONFLICT (id) DO NOTHING
            """,
            searchId,
            OffsetDateTime.ofInstant(
                occurredAt, ZoneOffset.UTC),
            sessionId
        );

        return findOwned(searchId, sessionId).isPresent();
    }

    public Optional<AnalyticsSearch> findOwned(
            UUID searchId,
            UUID sessionId) {

        var rows = jdbc.query("""
            SELECT
                id,
                session_id,
                catalog_keyword,
                language,
                started_at,
                submitted_at,
                completed_at,
                result_count,
                status
            FROM public.analytics_searches
            WHERE id = ?
              AND session_id = ?
            """,
            (rs, row) -> new AnalyticsSearch(
                rs.getObject("id", UUID.class),
                rs.getObject("session_id", UUID.class),
                rs.getString("catalog_keyword"),
                rs.getString("language"),
                rs.getObject(
                    "started_at",
                    OffsetDateTime.class
                ).toInstant(),
                toInstant(rs.getObject(
                    "submitted_at",
                    OffsetDateTime.class)),
                toInstant(rs.getObject(
                    "completed_at",
                    OffsetDateTime.class)),
                rs.getObject("result_count", Integer.class),
                AnalyticsSearchStatus.valueOf(
                    rs.getString("status"))
            ),
            searchId,
            sessionId
        );

        return rows.stream().findFirst();
    }

    public void markSubmitted(
            UUID searchId,
            UUID sessionId,
            Instant occurredAt) {

        jdbc.update("""
            UPDATE public.analytics_searches
            SET submitted_at = COALESCE(submitted_at, ?),
                status = 'SUBMITTED'
            WHERE id = ?
              AND session_id = ?
              AND status = 'STARTED'
            """,
            OffsetDateTime.ofInstant(
                occurredAt, ZoneOffset.UTC),
            searchId,
            sessionId
        );
    }

    public void markFinished(
            UUID searchId,
            UUID sessionId,
            AnalyticsSearchStatus status,
            Instant occurredAt) {

        if (status != AnalyticsSearchStatus.CLEARED
                && status != AnalyticsSearchStatus.ABANDONED) {

            throw new IllegalArgumentException(
                    "Invalid terminal search status");
        }

        jdbc.update("""
            UPDATE public.analytics_searches
            SET status = ?,
                completed_at = COALESCE(completed_at, ?)
            WHERE id = ?
              AND session_id = ?
              AND status IN (
                  'STARTED',
                  'SUBMITTED',
                  'RESULTS',
                  'NO_RESULTS'
              )
            """,
            status.name(),
            OffsetDateTime.ofInstant(
                occurredAt, ZoneOffset.UTC),
            searchId,
            sessionId
        );
    }

    private Instant toInstant(OffsetDateTime value) {
        return value == null ? null : value.toInstant();
    }
}