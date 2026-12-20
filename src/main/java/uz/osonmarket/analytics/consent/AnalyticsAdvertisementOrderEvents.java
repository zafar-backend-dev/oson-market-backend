package uz.osonmarket.analytics.consent;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
public class AnalyticsAdvertisementOrderEvents {

    private static final Logger log =
        LoggerFactory.getLogger(
            AnalyticsAdvertisementOrderEvents.class
        );

    private final AnalyticsAdvertisementOrderService service;

    public AnalyticsAdvertisementOrderEvents(
            AnalyticsAdvertisementOrderService service) {
        this.service = service;
    }

    public void afterCommittedOrder(
            UUID userId,
            UUID orderId,
            boolean reviewerTest) {

        try {

            if (!service.isEnabled()
                    || reviewerTest
                    || userId == null
                    || orderId == null) {
                return;
            }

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
                                service.attributeOrder(
                                    userId,
                                    orderId
                                );

                            } catch (RuntimeException ex) {

                                log.warn(
                                    "Order advertisement "
                                    + "attribution skipped: {}",
                                    ex.getClass().getSimpleName()
                                );
                            }
                        }
                    }
                );

        } catch (RuntimeException ex) {

            log.warn(
                "Order attribution registration skipped: {}",
                ex.getClass().getSimpleName()
            );
        }
    }
}