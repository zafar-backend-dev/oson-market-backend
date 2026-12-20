BEGIN;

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
        ORDER BY p.queue_seq
        FOR UPDATE
    LOOP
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

COMMIT;