package uz.osonmarket.analytics.repository;

import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import uz.osonmarket.analytics.enums.AnalyticsAdminAction;

@Repository
public class AnalyticsAdminAuditRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsAdminAuditRepository(
            JdbcTemplate jdbc) {

        this.jdbc = jdbc;
    }

    public void record(
            UUID adminUserId,
            UUID subjectId,
            AnalyticsAdminAction action) {

        int inserted = jdbc.update("""
            INSERT INTO public.analytics_admin_access (
                id,
                admin_user_id,
                subject_id,
                action_code,
                accessed_at
            )
            VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)
            """,
            UUID.randomUUID(),
            adminUserId,
            subjectId,
            action.name()
        );

        if (inserted != 1) {

            throw new IllegalStateException(
                "Analytics access audit failed");
        }
    }
}