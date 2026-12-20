-- Flyway owns the transaction. Do not modify earlier manual migrations.
SET LOCAL lock_timeout = '10s';
SELECT pg_advisory_xact_lock(20270107, 541);
LOCK TABLE hamyon_v2_payments IN ACCESS EXCLUSIVE MODE;

CREATE FUNCTION hamyon_v2_verified_cancel(
    payment_state text, provider_state text, provider_id text,
    provider_created timestamptz, cancelled timestamptz,
    provider_paid timestamptz, confirmed timestamptz, failure text
) RETURNS boolean LANGUAGE sql IMMUTABLE PARALLEL SAFE AS $$
    SELECT COALESCE(payment_state = 'CANCELLED' AND provider_state = 'cancel'
        AND provider_id IS NOT NULL AND provider_created IS NOT NULL
        AND cancelled IS NOT NULL AND provider_paid IS NULL AND confirmed IS NULL
        AND (failure IS NULL OR failure = 'RECONCILIATION_REQUIRED'), FALSE)
$$;

ALTER TABLE hamyon_v2_payments ADD COLUMN retry_closed_at timestamptz;
COMMENT ON COLUMN hamyon_v2_payments.retry_closed_at IS
    'Verified cancellation retired this attempt from order admission, never from financial attribution.';

-- A permanent historical marker prevents a late paid observation from colliding
-- with the new WAITING attempt's order uniqueness. It does not grant retry by itself.
CREATE FUNCTION hamyon_v2_mark_retry_closed() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    -- Callers acquire the shared advisory lock before row locks.
    IF TG_OP = 'UPDATE' AND OLD.retry_closed_at IS NOT NULL THEN
        NEW.retry_closed_at := OLD.retry_closed_at;
    ELSE
        NEW.retry_closed_at := NULL;
        IF hamyon_v2_verified_cancel(NEW.state, NEW.provider_status,
            NEW.provider_payment_id, NEW.provider_created_at, NEW.cancelled_at,
            NEW.provider_paid_at, NEW.confirmed_at, NEW.failure_code)
            AND NOT EXISTS (SELECT 1 FROM payments p WHERE p.hamyon_attempt_id = NEW.id)
            AND NOT EXISTS (SELECT 1 FROM payment_transactions t WHERE t.hamyon_attempt_id = NEW.id)
        THEN
            NEW.retry_closed_at := NEW.cancelled_at;
        END IF;
    END IF;
    RETURN NEW;
END
$$;
CREATE TRIGGER hamyon_v2_retry_closed
BEFORE INSERT OR UPDATE ON hamyon_v2_payments
FOR EACH ROW EXECUTE FUNCTION hamyon_v2_mark_retry_closed();

UPDATE hamyon_v2_payments h SET retry_closed_at = h.cancelled_at
WHERE hamyon_v2_verified_cancel(h.state, h.provider_status,
    h.provider_payment_id, h.provider_created_at, h.cancelled_at,
    h.provider_paid_at, h.confirmed_at, h.failure_code)
    AND NOT EXISTS (SELECT 1 FROM payments p WHERE p.hamyon_attempt_id = h.id)
    AND NOT EXISTS (SELECT 1 FROM payment_transactions t WHERE t.hamyon_attempt_id = h.id);

DROP INDEX hamyon_v2_active_order;
CREATE UNIQUE INDEX hamyon_v2_active_order ON hamyon_v2_payments(order_id)
WHERE retry_closed_at IS NULL AND (
    state IN ('WAITING','RESERVED','CREATING','PENDING','UNKNOWN','EXPIRED','PAID','REVIEW','CONFIRMED')
    OR reconciliation_required
);
-- Keep both destination/shop amount indexes and all reconciliation flags intact.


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
        -- Order safety and financial attribution are separate from queue admission.
        IF EXISTS (
            SELECT 1 FROM hamyon_v2_payments b
            WHERE b.order_id = candidate.order_id AND b.id <> candidate.id
              AND (b.state IN ('WAITING','RESERVED','CREATING','PENDING',
                              'UNKNOWN','EXPIRED','PAID','REVIEW','CONFIRMED')
                   OR b.reconciliation_required)
              AND NOT (
                  b.retry_closed_at IS NOT NULL
                  AND hamyon_v2_verified_cancel(b.state, b.provider_status,
                      b.provider_payment_id, b.provider_created_at, b.cancelled_at,
                      b.provider_paid_at, b.confirmed_at, b.failure_code)
                  AND NOT EXISTS (SELECT 1 FROM payments p WHERE p.hamyon_attempt_id = b.id)
                  AND NOT EXISTS (SELECT 1 FROM payment_transactions t WHERE t.hamyon_attempt_id = b.id)
              )
        ) THEN
            CONTINUE;
        END IF;

        IF EXISTS (
            SELECT 1
            FROM hamyon_v2_payments b
            WHERE b.id <> candidate.id
              AND b.amount = candidate.amount
              AND (
                  b.shop_id = candidate.shop_id
                  OR b.destination_account_id =
                     candidate.destination_account_id
              )
              AND (
                  b.state IN (
                      'RESERVED', 'CREATING', 'PENDING',
                      'UNKNOWN', 'EXPIRED', 'PAID', 'REVIEW'
                  )
                  OR b.reconciliation_required
                  OR (
                      b.state = 'WAITING'
                      AND b.queue_seq < candidate.queue_seq
                  )
              )
        ) THEN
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


-- Installed last, in the same transaction as index, trigger and FIFO changes.
CREATE FUNCTION hamyon_v2_retry_schema_version() RETURNS integer
LANGUAGE sql IMMUTABLE AS $$ SELECT 2027020401 $$;
