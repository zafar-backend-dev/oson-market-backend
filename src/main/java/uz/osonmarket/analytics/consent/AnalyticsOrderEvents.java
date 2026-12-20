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
public class AnalyticsOrderEvents {

    private static final Logger log =
            LoggerFactory.getLogger(AnalyticsOrderEvents.class);

    private final AnalyticsServerEventService service;
    private final AnalyticsAdvertisementOrderEvents advertisementOrders;
    private final boolean enabled;

    public AnalyticsOrderEvents(
            AnalyticsServerEventService service,
            AnalyticsAdvertisementOrderEvents advertisementOrders,
            @Value("${app.analytics.server-events.enabled:false}")
            boolean enabled) {

        this.service = service;
        this.advertisementOrders = advertisementOrders;
        this.enabled = enabled;
    }

    public void afterCommit(
            UUID userId,
            UUID orderId,
            EventType type,
            Instant occurredAt,
            boolean reviewerTest) {

        if (type == EventType.ORDER_CREATED
                && occurredAt != null) {

            advertisementOrders.afterCommittedOrder(
                userId,
                orderId,
                reviewerTest
            );
        }

        if (!enabled || reviewerTest
                || userId == null
                || orderId == null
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
                                    orderId,
                                    occurredAt,
                                    false
                                );
                            } catch (RuntimeException ex) {
                                log.warn(
                                    "Order analytics skipped: {}",
                                    ex.getClass().getSimpleName()
                                );
                            }
                        }
                    }
                );

        } catch (RuntimeException ex) {
            log.warn(
                "Order analytics registration skipped: {}",
                ex.getClass().getSimpleName()
            );
        }
    }
}