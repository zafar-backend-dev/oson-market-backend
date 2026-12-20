package uz.osonmarket.analytics.consent;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
public class AnalyticsAdvertisementClickEvents {

    private static final Logger log =
        LoggerFactory.getLogger(
            AnalyticsAdvertisementClickEvents.class
        );

    private final AnalyticsAdvertisementClickService clicks;

    public AnalyticsAdvertisementClickEvents(
            AnalyticsAdvertisementClickService clicks) {
        this.clicks = clicks;
    }

    public void afterCommittedClick(
            UUID userId,
            UUID advertisementId,
            UUID impressionId,
            UUID clickEventId) {

        try {

            if (!clicks.isEnabled()
                    || userId == null
                    || advertisementId == null
                    || impressionId == null
                    || clickEventId == null) {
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

                                clicks.recordVerifiedClick(
                                    userId,
                                    advertisementId,
                                    impressionId,
                                    clickEventId
                                );

                            } catch (RuntimeException ex) {

                                log.warn(
                                    "Advertisement attribution "
                                    + "capture failed: {}",
                                    ex.getClass().getSimpleName()
                                );
                            }
                        }
                    }
                );

        } catch (RuntimeException ex) {

            log.warn(
                "Advertisement attribution "
                + "registration failed: {}",
                ex.getClass().getSimpleName()
            );
        }
    }
}