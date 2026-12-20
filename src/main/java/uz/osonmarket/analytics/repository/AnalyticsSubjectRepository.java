package uz.osonmarket.analytics.repository;

import java.util.UUID;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import uz.osonmarket.analytics.identity.AnalyticsSubject;

@Repository
public class AnalyticsSubjectRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsSubjectRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<AnalyticsSubject> findByUserId(
            UUID userId) {

        return jdbc.query("""
            SELECT id, user_id
            FROM public.analytics_subjects
            WHERE user_id = ?
            """,
            (rs, row) -> new AnalyticsSubject(
                rs.getObject("id", UUID.class),
                rs.getObject("user_id", UUID.class)
            ),
            userId
        ).stream().findFirst();
    }

    public AnalyticsSubject createForUser(UUID userId) {

        UUID subjectId = UUID.randomUUID();

        jdbc.update("""
            INSERT INTO public.analytics_subjects
                (id, user_id)
            VALUES (?, ?)
            ON CONFLICT (user_id) DO NOTHING
            """, subjectId, userId);

        return findByUserId(userId).orElseThrow();
    }
}