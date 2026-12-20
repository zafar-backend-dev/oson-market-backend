-- 01.4: report the real hold, align legacy/FIFO/dispatch; never release money holds.
SET LOCAL lock_timeout = '10s';
SELECT pg_advisory_xact_lock(20270107, 541);

CREATE FUNCTION hamyon_v2_legacy_blocks_retry(
    requested_order uuid, requested_amount numeric,
    requested_shop text, requested_destination uuid
) RETURNS boolean LANGUAGE sql STABLE AS $legacy$
SELECT EXISTS (
                        SELECT 1
                        FROM hamyon_payment_attempts legacy
WHERE legacy.state IN (
    'CREATING','UNKNOWN','OPEN','REVIEW'
)
AND NOT EXISTS (
    SELECT 1
    FROM hamyon_v2_payments v2
    JOIN payment_transactions t
      ON t.hamyon_attempt_id = v2.id
    JOIN payments p ON p.id = t.payment_id
    WHERE v2.id = legacy.id
      AND v2.order_id = legacy.order_id
      AND v2.user_id = legacy.user_id
      AND v2.provider_payment_id = legacy.provider_payment_id
      AND v2.shop_id = legacy.shop_id
      AND v2.bank_card_id = legacy.bank_card_id
      AND v2.destination_account_id =
          legacy.destination_account_id
      AND v2.amount = legacy.amount
      AND v2.currency = legacy.currency
      AND v2.state = 'CONFIRMED'
      AND v2.provider_status = 'paid'
      AND v2.reconciliation_required IS FALSE
      AND t.kind = 'PAYMENT_CAPTURE'
      AND t.confirmation_source = 'HAMYON_API'
      AND t.amount = legacy.amount
      AND t.currency = legacy.currency
      AND t.destination_account_id =
          legacy.destination_account_id
      AND p.order_id = legacy.order_id
      AND p.status = 'APPROVED'
)
                        AND (
                            order_id = requested_order
                            OR (
                                amount = requested_amount
                                AND (
                                    shop_id = requested_shop
                                    OR destination_account_id = requested_destination
                                )
                            )
                        )
                    )
$legacy$;

CREATE FUNCTION hamyon_v2_queue_block_reason(attempt uuid)
RETURNS text LANGUAGE sql STABLE AS $reason$
SELECT CASE
    WHEN h.state NOT IN ('WAITING','RESERVED') THEN 'attemptNotQueued'
    WHEN h.reconciliation_required OR h.retry_closed_at IS NOT NULL
        THEN 'financialReconciliationRequired'
    WHEN NOT EXISTS (SELECT 1 FROM electronic_payment_settings
                     WHERE id=1 AND active_system='HAMYON_API') THEN 'inactive'
    WHEN EXISTS (
        SELECT 1 FROM hamyon_v2_payments b
        WHERE b.id<>h.id AND b.order_id=h.order_id
          AND (b.state IN ('WAITING','RESERVED','CREATING','PENDING',
                          'UNKNOWN','EXPIRED','PAID','REVIEW','CONFIRMED')
               OR b.reconciliation_required)
          AND NOT (b.retry_closed_at IS NOT NULL AND
              hamyon_v2_verified_cancel(b.state,b.provider_status,b.provider_payment_id,
                  b.provider_created_at,b.cancelled_at,b.provider_paid_at,b.confirmed_at,b.failure_code)
              AND NOT EXISTS (SELECT 1 FROM payments p WHERE p.hamyon_attempt_id=b.id)
              AND NOT EXISTS (SELECT 1 FROM payment_transactions t WHERE t.hamyon_attempt_id=b.id))
    ) THEN 'orderVerificationRequired'
    WHEN EXISTS (
        SELECT 1 FROM hamyon_v2_payments b
        WHERE b.id<>h.id AND b.amount=h.amount
          AND (b.shop_id=h.shop_id OR b.destination_account_id=h.destination_account_id)
          AND b.reconciliation_required
    ) THEN 'financialReconciliationRequired'
    WHEN hamyon_v2_legacy_blocks_retry(h.order_id,h.amount,h.shop_id,h.destination_account_id)
        THEN 'legacyAttemptUnresolved'
    WHEN EXISTS (
        SELECT 1 FROM hamyon_v2_payments b
        WHERE b.id<>h.id AND b.amount=h.amount
          AND (b.shop_id=h.shop_id OR b.destination_account_id=h.destination_account_id)
          AND b.state IN ('RESERVED','CREATING','PENDING','UNKNOWN','EXPIRED','PAID','REVIEW')
    ) THEN 'activePaymentSameAmount'
    WHEN h.state='WAITING' AND EXISTS (
        SELECT 1 FROM hamyon_v2_payments b
        WHERE b.id<>h.id AND b.amount=h.amount AND b.state='WAITING'
          AND b.queue_seq<h.queue_seq
          AND (b.shop_id=h.shop_id OR b.destination_account_id=h.destination_account_id)
    ) THEN 'waitingForTurn'
    ELSE NULL END
FROM hamyon_v2_payments h WHERE h.id=attempt
$reason$;

CREATE OR REPLACE FUNCTION advance_hamyon_v2_queue()
RETURNS INTEGER
LANGUAGE plpgsql
AS $$
DECLARE
    candidate RECORD;
    advanced INTEGER := 0;
    affected INTEGER;
BEGIN
    PERFORM pg_advisory_xact_lock(20270107, 541);

    WITH expired AS (
        UPDATE hamyon_v2_payments
        SET state = 'LEFT',
            reserved_until = NULL,
            failure_code = 'RESERVATION_EXPIRED',
            updated_at = clock_timestamp()
        WHERE state = 'RESERVED'
          AND reserved_until <= clock_timestamp()
        RETURNING id
    )
    INSERT INTO hamyon_v2_events (
        payment_id, event_type, previous_state, new_state
    )
    SELECT id, 'RESERVATION_EXPIRED', 'RESERVED', 'LEFT'
    FROM expired;

    WITH expired AS (
        UPDATE hamyon_v2_payments
        SET state = 'EXPIRED',
            reconciliation_required = TRUE,
            updated_at = clock_timestamp()
        WHERE state = 'PENDING'
          AND expires_at <= clock_timestamp()
        RETURNING id
    )
    INSERT INTO hamyon_v2_events (
        payment_id, event_type, previous_state, new_state
    )
    SELECT id, 'PAYMENT_EXPIRED', 'PENDING', 'EXPIRED'
    FROM expired;

    IF NOT EXISTS (
        SELECT 1
        FROM electronic_payment_settings
        WHERE id = 1
          AND active_system = 'HAMYON_API'
    ) THEN
        RETURN 0;
    END IF;

    FOR candidate IN
        SELECT p.*
        FROM hamyon_v2_payments p
        WHERE p.state = 'WAITING'
          AND NOT p.reconciliation_required
          AND p.retry_closed_at IS NULL
        ORDER BY p.queue_seq
        FOR UPDATE
    LOOP
        IF hamyon_v2_queue_block_reason(candidate.id) IS NOT NULL THEN
            CONTINUE;
        END IF;

        UPDATE hamyon_v2_payments
        SET state = 'RESERVED',
            reserved_until =
                clock_timestamp() + INTERVAL '2 minutes',
            updated_at = clock_timestamp()
        WHERE id = candidate.id
          AND state = 'WAITING';

        GET DIAGNOSTICS affected = ROW_COUNT;

        IF affected = 1 THEN
            INSERT INTO hamyon_v2_events (
                payment_id, event_type,
                previous_state, new_state
            )
            VALUES (
                candidate.id, 'QUEUE_RESERVED',
                'WAITING', 'RESERVED'
            );

            advanced := advanced + 1;
        END IF;
    END LOOP;

    RETURN advanced;
END;
$$;



-- Financial destination/shop unique indexes and all reconciliation values stay intact.
CREATE OR REPLACE FUNCTION hamyon_v2_retry_schema_version() RETURNS integer
LANGUAGE sql IMMUTABLE AS $$ SELECT 2027020402 $$;
