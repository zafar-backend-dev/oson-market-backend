package uz.osonmarket.analytics.repository;

import java.util.UUID;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import uz.osonmarket.analytics.consent.AnalyticsConsent;

@Repository
public class AnalyticsConsentRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsConsentRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void initialize(
            UUID subjectId,
            int policyVersion) {

        jdbc.update("""
            INSERT INTO public.analytics_consents (
                subject_id,
                analytics_allowed,
                personalization_allowed,
                policy_version
            )
            VALUES (?, FALSE, FALSE, ?)
            ON CONFLICT (subject_id) DO NOTHING
            """, subjectId, policyVersion);
    }

    public Optional<AnalyticsConsent> find(
            UUID subjectId) {

        return jdbc.query("""
            SELECT subject_id,
                   analytics_allowed,
                   personalization_allowed,
                   policy_version,
                   updated_at
            FROM public.analytics_consents
            WHERE subject_id = ?
            """,
            (rs, row) -> new AnalyticsConsent(
                rs.getObject("subject_id", UUID.class),
                rs.getBoolean("analytics_allowed"),
                rs.getBoolean("personalization_allowed"),
                rs.getInt("policy_version"),
                rs.getTimestamp("updated_at").toInstant()
            ),
            subjectId
        ).stream().findFirst();
    }

    public void update(
            UUID subjectId,
            boolean analyticsAllowed,
            boolean personalizationAllowed,
            int policyVersion) {

        jdbc.update("""
            INSERT INTO public.analytics_consents (
                subject_id,
                analytics_allowed,
                personalization_allowed,
                policy_version,
                updated_at
            )
            VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)
            ON CONFLICT (subject_id)
            DO UPDATE SET
                analytics_allowed =
                    EXCLUDED.analytics_allowed,
                personalization_allowed =
                    EXCLUDED.personalization_allowed,
                policy_version =
                    EXCLUDED.policy_version,
                updated_at = CURRENT_TIMESTAMP
            """,
            subjectId,
            analyticsAllowed,
            personalizationAllowed,
            policyVersion
        );
    }

    public void closeActiveSessions(UUID subjectId) {

        jdbc.update("""
            UPDATE public.analytics_sessions
            SET ended_at = CURRENT_TIMESTAMP
            WHERE subject_id = ?
              AND ended_at IS NULL
            """, subjectId);
    }

    public void deleteAdvertisementAttribution(UUID subjectId) {

        if (Boolean.TRUE.equals(jdbc.queryForObject("""
            SELECT to_regclass(
                'public.analytics_advertisement_attributions'
            ) IS NOT NULL
            """, Boolean.class))) {

            jdbc.update("""
                DELETE FROM
                    public.analytics_advertisement_attributions
                WHERE subject_id = ?
                """, subjectId);
        }

        if (Boolean.TRUE.equals(jdbc.queryForObject("""
            SELECT to_regclass(
                'public.analytics_advertisement_clicks'
            ) IS NOT NULL
            """, Boolean.class))) {

            jdbc.update("""
                DELETE FROM
                    public.analytics_advertisement_clicks
                WHERE subject_id = ?
                """, subjectId);
        }
    }

    public void deleteBehaviorHistory(UUID subjectId) {

        deleteAdvertisementAttribution(subjectId);
        if (Boolean.TRUE.equals(jdbc.queryForObject("""
            SELECT to_regclass(
                'public.analytics_server_events'
            ) IS NOT NULL
            """, Boolean.class))) {

            jdbc.update("""
                DELETE FROM public.analytics_server_events
                WHERE subject_id = ?
                """, subjectId);
        }


        jdbc.update("""
            DELETE FROM public.analytics_sessions
            WHERE subject_id = ?
            """, subjectId);
    }
}