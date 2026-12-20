package uz.osonmarket.analytics.consent;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import uz.osonmarket.analytics.repository.AnalyticsServerEventRepository.EventType;


@Component
public class AnalyticsChatEvents {

    private static final Logger log =
            LoggerFactory.getLogger(AnalyticsChatEvents.class);

    private final AnalyticsServerEventService service;
    private final AnalyticsChatEligibility eligibility;
    private final boolean enabled;

    public AnalyticsChatEvents(
            AnalyticsServerEventService service,
            AnalyticsChatEligibility eligibility,
            @Value("${app.analytics.server-events.enabled:false}")
            boolean enabled) {

        this.service = service;
        this.eligibility = eligibility;
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void afterCommit(
            UUID userId,
            long messageId,
            int revision,
            EventType type,
            Instant occurredAt,
            boolean admin) {

        afterCommit(userId, messageId, revision,
                type, occurredAt, admin, null);
    }

    public void afterCommit(
            UUID userId,
            long messageId,
            int revision,
            EventType type,
            Instant occurredAt,
            boolean admin,
            UUID productId) {

        if (productId != null
                && type != EventType.CHAT_MESSAGE_SENT) {
            return;
        }

        if (!enabled || admin
                || userId == null
                || messageId <= 0
                || revision < 0
                || type == null
                || occurredAt == null) {
            return;
        }

        if (type != EventType.CHAT_MESSAGE_SENT
                && type != EventType.CHAT_MESSAGE_DELETED
                && type != EventType.CHAT_VOICE_SENT
                && type != EventType.CHAT_ATTACHMENT_SENT
                && type != EventType.CHAT_REACTION_ADDED) {
            return;
        }

        try {
            if (!TransactionSynchronizationManager
                    .isActualTransactionActive()
                    || !TransactionSynchronizationManager
                    .isSynchronizationActive()) {
                return;
            }



            String key = type == EventType.CHAT_REACTION_ADDED
                    ? "osonmarket:analytics:chat:reaction:v1:"
                        + userId + ":" + messageId + ":" + revision
                    : "osonmarket:analytics:chat:message:v1:"
                        + userId + ":" + messageId;

            UUID entityId = UUID.nameUUIDFromBytes(
                    key.getBytes(StandardCharsets.UTF_8));

            TransactionSynchronizationManager
                    .registerSynchronization(
                        new TransactionSynchronization() {

                            @Override
                            public void afterCommit() {
                                try {
                                    if (!eligibility.isEligible(userId)) {
                                        return;
                                    }

                                    service.record(
                                            userId,
                                            type,
                                            entityId,
                                            occurredAt,
                                            false,
                                            productId);
                                } catch (RuntimeException ex) {
                                    log.warn(
                                            "Chat analytics skipped: {}",
                                            ex.getClass().getSimpleName());
                                }
                            }
                        });

        } catch (RuntimeException ex) {
            log.warn(
                    "Chat analytics registration skipped: {}",
                    ex.getClass().getSimpleName());
        }
    }
}