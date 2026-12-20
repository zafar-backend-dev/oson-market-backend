package uz.osonmarket.analytics.repository;

import java.util.Set;
import java.util.HashSet;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AnalyticsEventTypeRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsEventTypeRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Set<String> findEnabledCodes() {
        return new HashSet<>(jdbc.queryForList("""
            SELECT code
            FROM public.analytics_event_types
            WHERE enabled = TRUE
            """, String.class));
    }
}