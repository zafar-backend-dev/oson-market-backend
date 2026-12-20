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
public class AnalyticsPaymentEvents {

    private static final Logger log =
            LoggerFactory.getLogger(AnalyticsPaymentEvents.class);

    private final AnalyticsServerEventService service;
    private final boolean enabled;

    public AnalyticsPaymentEvents(
            AnalyticsServerEventService service,
            @Value("${app.analytics.server-events.enabled:false}")
            boolean enabled) {

        this.service = service;
        this.enabled = enabled;
    }

    public void afterCommit(
            UUID userId,
            UUID paymentId,
            EventType type,
            Instant occurredAt,
            boolean reviewerTest) {

        if ((type != EventType.PAYMENT_SUCCEEDED
                && type != EventType.PAYMENT_FAILED
                && type != EventType.PAYMENT_CANCELLED)
                || !enabled || reviewerTest
                || userId == null
                || paymentId == null
                || type == null
                || occurredAt == null) {
            return;
        }

        try {
            if (!TransactionSynchronizationManager
                    .isActualTransactionActive()
                    || !TransactionSynchronizationManager
                    .isSynchronizationActive()) {
                return;
            }

            TransactionSynchronizationManager
                .registerSynchronization(
                    new TransactionSynchronization() {

                        @Override
                        public void afterCommit() {
                            try {
                                service.record(
                                    userId,
                                    type,
                                    paymentId,
                                    occurredAt,
                                    false
                                );
                            } catch (RuntimeException ex) {
                                log.warn(
                                    "Payment analytics skipped: {}",
                                    ex.getClass().getSimpleName()
                                );
                            }
                        }
                    }
                );

        } catch (RuntimeException ex) {
            log.warn(
                "Payment analytics registration skipped: {}",
                ex.getClass().getSimpleName()
            );
        }
    }
}