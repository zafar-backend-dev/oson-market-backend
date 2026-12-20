package uz.osonmarket.analytics.consent;

import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import uz.osonmarket.analytics.repository.AnalyticsServerEventRepository.EventType;

@Component
public class AnalyticsHamyonEvents {

    private static final Logger log =
            LoggerFactory.getLogger(AnalyticsHamyonEvents.class);

    private final AnalyticsServerEventService service;
    private final JdbcTemplate jdbc;
    private final boolean enabled;
    private final TransactionTemplate lookupTransaction;

    public AnalyticsHamyonEvents(
            AnalyticsServerEventService service,
            JdbcTemplate jdbc,
            PlatformTransactionManager manager,
            @Value("${app.analytics.server-events.enabled:false}")
            boolean enabled) {

        this.service = service;
        this.jdbc = jdbc;
        this.enabled = enabled;
        this.lookupTransaction = new TransactionTemplate(manager);
        this.lookupTransaction.setPropagationBehavior(
            org.springframework.transaction.TransactionDefinition
                .PROPAGATION_REQUIRES_NEW);
        this.lookupTransaction.setReadOnly(true);
    }

    public void afterCommit(
            UUID attemptId,
            EventType type) {

        if (!enabled || attemptId == null
                || (type != EventType.PAYMENT_CANCELLED
                    && type != EventType.PAYMENT_FAILED)) {
            return;
        }

        Instant occurredAt = Instant.now();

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
                                    record(
                                        attemptId,
                                        type,
                                        occurredAt);
                                } catch (RuntimeException ex) {
                                    log.warn(
                                        "Hamyon analytics skipped: {}",
                                        ex.getClass().getSimpleName());
                                }
                            }
                        });
        } catch (RuntimeException ex) {
            log.warn(
                "Hamyon analytics registration skipped: {}",
                ex.getClass().getSimpleName());
        }
    }

    private void record(
            UUID attemptId,
            EventType type,
            Instant occurredAt) {

        var owners = lookupTransaction.execute(tx -> jdbc.query("""
                SELECT h.user_id
                FROM public.hamyon_v2_payments h
                JOIN public.orders o ON o.id = h.order_id
                WHERE h.id = ?
                  AND h.user_id IS NOT NULL
                  AND h.user_id = o.user_id
                  AND o.reviewer_test_order IS FALSE
                  AND h.reconciliation_required IS FALSE
                  AND h.provider_paid_at IS NULL
                  AND h.confirmed_at IS NULL
                  AND NOT EXISTS (
                      SELECT 1 FROM public.payments p
                      WHERE p.hamyon_attempt_id = h.id
                  )
                  AND NOT EXISTS (
                      SELECT 1 FROM public.payment_transactions t
                      WHERE t.hamyon_attempt_id = h.id
                  )
                  AND (
                      (? = 'PAYMENT_CANCELLED'
                       AND h.state IN ('LEFT', 'CANCELLED'))
                      OR
                      (? = 'PAYMENT_FAILED'
                       AND h.state = 'FAILED')
                  )
                """,
                (rs, row) -> rs.getObject(1, UUID.class),
                attemptId,
                type.name(),
                type.name()));

        if (owners != null && owners.size() == 1) {
            service.record(
                owners.get(0),
                type,
                attemptId,
                occurredAt,
                false);
        }
    }
}