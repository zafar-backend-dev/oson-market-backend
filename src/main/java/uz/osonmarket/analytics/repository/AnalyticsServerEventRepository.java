package uz.osonmarket.analytics.repository;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class AnalyticsServerEventRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsServerEventRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean insert(
            UUID subjectId,
            EventType eventType,
            UUID entityId,
            Instant occurredAt) {

        return insert(subjectId, eventType, entityId,
                occurredAt, null);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean insert(
            UUID subjectId,
            EventType eventType,
            UUID entityId,
            Instant occurredAt,
            UUID productId) {

        if (productId != null
                && eventType != EventType.CHAT_MESSAGE_SENT) {
            return false;
        }

        Objects.requireNonNull(subjectId, "subjectId");
        Objects.requireNonNull(eventType, "eventType");
        Objects.requireNonNull(entityId, "entityId");
        Objects.requireNonNull(occurredAt, "occurredAt");

        return jdbc.update("""
            INSERT INTO public.analytics_server_events (
                event_id,
                subject_id,
                event_type,
                entity_type,
                entity_id,
                occurred_at,
                product_id
            )
            SELECT ?, ?, e.code, ?, ?, ?, ?
            FROM public.analytics_event_types e
            WHERE e.code = ?
              AND e.enabled = TRUE
            ON CONFLICT ON CONSTRAINT
                uq_analytics_server_business_event
            DO NOTHING
            """,
            UUID.randomUUID(),
            subjectId,
            eventType.entityType(),
            entityId,
            OffsetDateTime.ofInstant(
                occurredAt, ZoneOffset.UTC
            ),
            productId,
            eventType.name()
        ) == 1;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public int deleteBySubject(UUID subjectId) {
        Objects.requireNonNull(subjectId, "subjectId");

        return jdbc.update("""
            DELETE FROM public.analytics_server_events
            WHERE subject_id = ?
            """, subjectId);
    }

    public enum EventType {

        ORDER_CREATED("ORDER"),
        ORDER_CANCELLED("ORDER"),
        ORDER_COMPLETED("ORDER"),
        PAYMENT_SUCCEEDED("PAYMENT"),
        PAYMENT_FAILED("PAYMENT"),
        PAYMENT_CANCELLED("PAYMENT"),
        CHAT_MESSAGE_SENT("CHAT_MESSAGE"),
        CHAT_MESSAGE_DELETED("CHAT_MESSAGE"),
        CHAT_VOICE_SENT("CHAT_MESSAGE"),
        CHAT_ATTACHMENT_SENT("CHAT_MESSAGE"),
        CHAT_REACTION_ADDED("CHAT_REACTION"),
        PROFILE_UPDATED("PROFILE_CHANGE"),
        AVATAR_CHANGED("PROFILE_CHANGE"),
        LOGIN_SUCCEEDED("AUTH_LOGIN");

        private final String entityType;

        EventType(String entityType) {
            this.entityType = entityType;
        }

        public String entityType() {
            return entityType;
        }
    }
}