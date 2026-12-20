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
public class AnalyticsAuthEvents {

    private static final Logger log =
            LoggerFactory.getLogger(AnalyticsAuthEvents.class);

    private final AnalyticsServerEventService service;
    private final AnalyticsChatEligibility eligibility;
    private final boolean enabled;

    public AnalyticsAuthEvents(
            AnalyticsServerEventService service,
            AnalyticsChatEligibility eligibility,
            @Value("${app.analytics.server-events.enabled:false}")
            boolean enabled) {

        this.service = service;
        this.eligibility = eligibility;
        this.enabled = enabled;
    }

    public void loginSucceeded(
            UUID userId,
            UUID authSessionId) {

        if (!enabled || userId == null || authSessionId == null) {
            return;
        }

        Instant occurredAt = Instant.now();

        try {
            if (TransactionSynchronizationManager
                    .isActualTransactionActive()) {

                if (!TransactionSynchronizationManager
                        .isSynchronizationActive()) {
                    return;
                }

                TransactionSynchronizationManager
                    .registerSynchronization(
                        new TransactionSynchronization() {
                            @Override
                            public void afterCommit() {
                                record(userId, authSessionId, occurredAt);
                            }
                        });
                return;
            }

            record(userId, authSessionId, occurredAt);

        } catch (RuntimeException ex) {
            log.warn("Auth analytics skipped: {}",
                    ex.getClass().getSimpleName());
        }
    }

    private void record(
            UUID userId,
            UUID authSessionId,
            Instant occurredAt) {

        try {
            if (!eligibility.isEligible(userId)) {
                return;
            }

            service.record(
                    userId,
                    EventType.LOGIN_SUCCEEDED,
                    authSessionId,
                    occurredAt,
                    false);

        } catch (RuntimeException ex) {
            log.warn("Login analytics skipped: {}",
                    ex.getClass().getSimpleName());
        }
    }
}