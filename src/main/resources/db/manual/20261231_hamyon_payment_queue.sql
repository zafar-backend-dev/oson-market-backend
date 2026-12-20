BEGIN;

ALTER TABLE public.hamyon_payment_attempts
    ADD COLUMN user_id uuid REFERENCES public.users(id) ON DELETE SET NULL,
    ADD COLUMN provider_order_id uuid GENERATED ALWAYS AS (id) STORED,
    ADD COLUMN destination_account_id uuid,
    ADD COLUMN queue_seq bigint GENERATED ALWAYS AS IDENTITY,
    ADD COLUMN reserved_until timestamptz,
    ADD COLUMN confirmed_at timestamptz,
    ADD COLUMN review_reason varchar(32),
    ADD COLUMN queue_end_reason varchar(24);

UPDATE public.hamyon_payment_attempts a
SET user_id = o.user_id, destination_account_id = c.destination_account_id
FROM public.orders o, public.payment_bank_cards c
WHERE o.id = a.order_id AND c.id = a.bank_card_id;

ALTER TABLE public.hamyon_payment_attempts
    ALTER COLUMN destination_account_id SET NOT NULL,
    ALTER COLUMN state SET DEFAULT 'WAITING',
    DROP CONSTRAINT hamyon_payment_attempts_state_check,
    DROP CONSTRAINT hamyon_payment_attempts_check;

UPDATE public.hamyon_payment_attempts SET state = 'REVIEW', review_reason = 'EXPIRED'
WHERE state = 'EXPIRED' OR (state = 'OPEN' AND expires_at <= clock_timestamp());

UPDATE public.hamyon_payment_attempts a SET state = 'REVIEW', review_reason = 'UNKNOWN'
WHERE a.state IN ('OPEN','CREATING','UNKNOWN') AND EXISTS (
    SELECT 1 FROM public.hamyon_payment_attempts b
    WHERE a.id <> b.id AND b.state IN ('OPEN','CREATING','UNKNOWN','REVIEW')
      AND (a.order_id = b.order_id OR (a.amount = b.amount
          AND (a.shop_id = b.shop_id OR a.destination_account_id = b.destination_account_id OR a.bank_card_id = b.bank_card_id)))
);

DROP INDEX public.hamyon_payment_active_order;
DROP INDEX public.hamyon_payment_active_amount;

ALTER TABLE public.hamyon_payment_attempts
    ADD CONSTRAINT hamyon_payment_attempts_state_check
    CHECK (state IN ('WAITING','RESERVED','LEFT','INVALID','CREATING','UNKNOWN','OPEN','REVIEW','RELEASED','CONFIRMED')),
    ADD CONSTRAINT hamyon_payment_attempts_queue_seq_key UNIQUE (queue_seq),
    ADD CONSTRAINT hamyon_payment_attempts_lease_check CHECK ((state = 'RESERVED') = (reserved_until IS NOT NULL)),
    ADD CONSTRAINT hamyon_payment_attempts_confirmation_check CHECK ((state = 'CONFIRMED') = (confirmed_at IS NOT NULL)),
    ADD CONSTRAINT hamyon_payment_attempts_provider_fields_check CHECK (
        (provider_payment_id IS NULL) = (expires_at IS NULL)
        AND (state NOT IN ('OPEN','CONFIRMED') OR provider_payment_id IS NOT NULL)
        AND (state NOT IN ('WAITING','RESERVED','LEFT','INVALID','CREATING','UNKNOWN') OR provider_payment_id IS NULL)
    ),
    ADD CONSTRAINT hamyon_payment_attempts_review_check CHECK (
        review_reason IS NULL OR (state IN ('UNKNOWN','REVIEW','RELEASED') AND review_reason IN (
            'EXPIRED','LATE','UNDERPAID','OVERPAID','WRONG_AMOUNT','DUPLICATE','TIMEOUT','UNATTRIBUTED','UNKNOWN'))
    );

CREATE UNIQUE INDEX hamyon_payment_live_order ON public.hamyon_payment_attempts(order_id)
    WHERE state IN ('WAITING','RESERVED','CREATING','UNKNOWN','OPEN');
CREATE UNIQUE INDEX hamyon_payment_occupied_shop ON public.hamyon_payment_attempts(shop_id, amount)
    WHERE state IN ('RESERVED','CREATING','UNKNOWN','OPEN');
CREATE UNIQUE INDEX hamyon_payment_occupied_destination ON public.hamyon_payment_attempts(destination_account_id, amount)
    WHERE state IN ('RESERVED','CREATING','UNKNOWN','OPEN');
CREATE UNIQUE INDEX hamyon_payment_occupied_card ON public.hamyon_payment_attempts(bank_card_id, amount)
    WHERE state IN ('RESERVED','CREATING','UNKNOWN','OPEN');
CREATE INDEX hamyon_payment_review_amount ON public.hamyon_payment_attempts(amount) WHERE state = 'REVIEW';
CREATE INDEX hamyon_payment_waiting_amount ON public.hamyon_payment_attempts(amount, queue_seq) WHERE state = 'WAITING';
CREATE INDEX hamyon_payment_open_expiry ON public.hamyon_payment_attempts(expires_at) WHERE state = 'OPEN';
CREATE INDEX hamyon_payment_reservation_expiry ON public.hamyon_payment_attempts(reserved_until) WHERE state = 'RESERVED';

CREATE FUNCTION public.advance_hamyon_queue() RETURNS void
LANGUAGE plpgsql SET search_path = pg_catalog, public AS $body$
DECLARE
    current_config public.electronic_payment_settings%ROWTYPE;
    candidate record;
    tick timestamptz;
BEGIN
    SELECT * INTO current_config FROM public.electronic_payment_settings WHERE id = 1 FOR UPDATE;
    tick := clock_timestamp();

    UPDATE public.hamyon_payment_attempts SET state = 'REVIEW', review_reason = 'EXPIRED'
    WHERE state = 'OPEN' AND expires_at <= tick;

    UPDATE public.hamyon_payment_attempts SET state = 'LEFT', reserved_until = NULL, queue_end_reason = 'reservationExpired'
    WHERE state = 'RESERVED' AND reserved_until <= tick;

    UPDATE public.hamyon_payment_attempts a
    SET state = 'INVALID', reserved_until = NULL, queue_end_reason = 'orderUnavailable'
    FROM public.orders o LEFT JOIN public.order_ledger_totals ledger ON ledger.order_id = o.id,
         public.payment_bank_cards card
    WHERE a.order_id = o.id AND card.id = a.bank_card_id AND a.state IN ('WAITING','RESERVED')
      AND (a.user_id IS NULL OR a.user_id IS DISTINCT FROM o.user_id
           OR o.reviewer_test_order OR o.paid_at IS NOT NULL
           OR NOT COALESCE(o.status IN ('PENDING','NEW_UNPAID')
               OR (o.status IN ('PROCESSING','READY_FOR_PICKUP','READY_FOR_DELIVERY','OUT_FOR_DELIVERY','DELIVERY_FAILED')
                   AND EXISTS (SELECT 1 FROM public.payments p WHERE p.order_id = o.id AND p.payment_method_code = 'CASH')), false)
           OR o.currency_code IS DISTINCT FROM a.currency
           OR GREATEST(o.grand_total - GREATEST(COALESCE(ledger.captured, 0) - COALESCE(ledger.refunded, 0), 0), 0)
              - COALESCE((SELECT SUM(p.requested_amount) FROM public.payments p
                          WHERE p.order_id = o.id AND p.status IN ('SUBMITTED','UNDER_REVIEW')), 0) IS DISTINCT FROM a.amount
           OR a.shop_id IS DISTINCT FROM current_config.hamyon_shop_id
           OR a.bank_card_id IS DISTINCT FROM current_config.hamyon_card_id
           OR NOT card.active OR card.retired_at IS NOT NULL
           OR card.holder_name IS NULL OR card.card_currency IS DISTINCT FROM a.currency OR card.card_country IS NULL
           OR (card.card_minimum_amount IS NOT NULL AND a.amount < card.card_minimum_amount)
           OR (card.card_maximum_amount IS NOT NULL AND a.amount > card.card_maximum_amount));

    IF current_config.active_system IS DISTINCT FROM 'HAMYON_API' THEN
        RETURN;
    END IF;

    FOR candidate IN
        SELECT a.id, a.amount, a.shop_id, a.destination_account_id, a.bank_card_id, a.queue_seq
        FROM public.hamyon_payment_attempts a WHERE a.state = 'WAITING' ORDER BY a.queue_seq
    LOOP
        UPDATE public.hamyon_payment_attempts SET state = 'RESERVED', reserved_until = tick + interval '2 minutes'
        WHERE id = candidate.id AND state = 'WAITING'
          AND NOT EXISTS (
              SELECT 1 FROM public.hamyon_payment_attempts blocker
              WHERE blocker.amount = candidate.amount
                AND (blocker.shop_id = candidate.shop_id OR blocker.destination_account_id = candidate.destination_account_id
                    OR blocker.bank_card_id = candidate.bank_card_id)
                AND (blocker.state IN ('RESERVED','CREATING','UNKNOWN','OPEN','REVIEW')
                    OR (blocker.state = 'WAITING' AND blocker.queue_seq < candidate.queue_seq))
          );
    END LOOP;
END
$body$;

COMMIT;
