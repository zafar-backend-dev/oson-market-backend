package uz.osonmarket.analytics.consent;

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
public class AnalyticsProfileEvents {

    private static final Logger log =
            LoggerFactory.getLogger(AnalyticsProfileEvents.class);

    private final AnalyticsServerEventService service;
    private final AnalyticsChatEligibility eligibility;
    private final boolean enabled;

    public AnalyticsProfileEvents(
            AnalyticsServerEventService service,
            AnalyticsChatEligibility eligibility,
            @Value("${app.analytics.server-events.enabled:false}")
            boolean enabled) {

        this.service = service;
        this.eligibility = eligibility;
        this.enabled = enabled;
    }

    public void profileUpdated(UUID userId) {
        afterCommit(userId, EventType.PROFILE_UPDATED);
    }

    public void avatarChanged(UUID userId) {
        afterCommit(userId, EventType.AVATAR_CHANGED);
    }

    private void afterCommit(
            UUID userId,
            EventType type) {

        if (!enabled || userId == null) {
            return;
        }

        try {
            if (!TransactionSynchronizationManager
                    .isActualTransactionActive()
                    || !TransactionSynchronizationManager
                    .isSynchronizationActive()) {
                return;
            }

            UUID operationId = UUID.randomUUID();
            Instant occurredAt = Instant.now();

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
                                            operationId,
                                            occurredAt,
                                            false);

                                } catch (RuntimeException ex) {
                                    log.warn(
                                        "Profile analytics skipped: {}",
                                        ex.getClass().getSimpleName());
                                }
                            }
                        });

        } catch (RuntimeException ex) {
            log.warn(
                "Profile analytics registration skipped: {}",
                ex.getClass().getSimpleName());
        }
    }
}