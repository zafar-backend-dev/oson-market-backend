package uz.osonmarket.analytics.maintenance;

import java.util.concurrent.atomic.AtomicBoolean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "app.analytics.reconciliation",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = false
)
public class AnalyticsSessionReconciliationScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(
                    AnalyticsSessionReconciliationScheduler.class);

    private static final int BATCH_SIZE = 500;

    private final JdbcTemplate jdbc;

    private final AtomicBoolean running =
            new AtomicBoolean(false);

    public AnalyticsSessionReconciliationScheduler(
            JdbcTemplate jdbc) {

        this.jdbc = jdbc;
    }

    @Scheduled(
            initialDelayString =
                    "${app.analytics.reconciliation.initial-delay-ms:30000}",
            fixedDelayString =
                    "${app.analytics.reconciliation.delay-ms:60000}"
    )
    public void reconcile() {

        if (!running.compareAndSet(false, true)) {
            return;
        }

        try {

            Integer updated = jdbc.queryForObject(
                    """
                    SELECT public.analytics_reconcile_closed_sessions(?)
                    """,
                    Integer.class,
                    BATCH_SIZE
            );

            if (updated != null && updated > 0) {

                log.info(
                        "Analytics reconciliation closed {} sessions",
                        updated
                );
            }

        } catch (RuntimeException exception) {

            log.warn(
                    "Analytics reconciliation failed: {}",
                    exception.getClass().getSimpleName()
            );

        } finally {

            running.set(false);
        }
    }
}