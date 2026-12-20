BEGIN;

CREATE TABLE hamyon_v2_payments (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES orders(id),
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    idempotency_key UUID NOT NULL,
    shop_id VARCHAR(128) NOT NULL,
    destination_account_id UUID NOT NULL,
    amount NUMERIC(19,2) NOT NULL CHECK (amount > 0),
    currency VARCHAR(3) NOT NULL DEFAULT 'UZS'
        CHECK (currency = 'UZS'),

    queue_seq BIGINT GENERATED ALWAYS AS IDENTITY UNIQUE,

    state VARCHAR(20) NOT NULL DEFAULT 'WAITING'
        CHECK (state IN (
            'WAITING', 'RESERVED', 'CREATING',
            'PENDING', 'PAID', 'CANCELLED',
            'EXPIRED', 'UNKNOWN', 'REVIEW',
            'CONFIRMED', 'FAILED', 'LEFT'
        )),

    provider_payment_id VARCHAR(128) UNIQUE,
    provider_status VARCHAR(10)
        CHECK (provider_status IN ('pending','paid','cancel')),

    reserved_until TIMESTAMPTZ,
    expires_at TIMESTAMPTZ,
    provider_created_at TIMESTAMPTZ,
    provider_paid_at TIMESTAMPTZ,

    prepare_received_at TIMESTAMPTZ,
    complete_received_at TIMESTAMPTZ,

    confirmed_at TIMESTAMPTZ,
    cancelled_at TIMESTAMPTZ,

    reconciliation_required BOOLEAN NOT NULL DEFAULT FALSE,
    failure_code VARCHAR(64),

    created_at TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp(),

    UNIQUE (order_id, idempotency_key),

    CHECK (
        state NOT IN ('PENDING','PAID','CONFIRMED')
        OR provider_payment_id IS NOT NULL
    ),

    CHECK (
        (state = 'CONFIRMED') = (confirmed_at IS NOT NULL)
    ),

    CHECK (
        state <> 'CONFIRMED'
        OR (
            provider_status IS NOT DISTINCT FROM 'paid'
            AND provider_paid_at IS NOT NULL
            AND NOT reconciliation_required
        )
    ),

    CHECK (
        provider_paid_at IS NULL
        OR (
            provider_created_at IS NOT NULL
            AND provider_paid_at >= provider_created_at
        )
    )
);

CREATE UNIQUE INDEX hamyon_v2_active_order
ON hamyon_v2_payments(order_id)
WHERE state IN (
    'WAITING','RESERVED','CREATING','PENDING',
    'UNKNOWN','EXPIRED','PAID','REVIEW'
) OR reconciliation_required;

CREATE UNIQUE INDEX hamyon_v2_active_destination_amount
ON hamyon_v2_payments(destination_account_id, amount)
WHERE state IN (
    'RESERVED','CREATING','PENDING',
    'UNKNOWN','EXPIRED','PAID','REVIEW'
) OR reconciliation_required;

CREATE UNIQUE INDEX hamyon_v2_active_shop_amount
ON hamyon_v2_payments(shop_id, amount)
WHERE state IN (
    'RESERVED','CREATING','PENDING',
    'UNKNOWN','EXPIRED','PAID','REVIEW'
) OR reconciliation_required;

CREATE INDEX hamyon_v2_waiting_queue
ON hamyon_v2_payments(queue_seq)
WHERE state = 'WAITING';

CREATE TABLE hamyon_v2_events (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    payment_id UUID NOT NULL REFERENCES hamyon_v2_payments(id),
    event_type VARCHAR(64) NOT NULL,
    previous_state VARCHAR(20),
    new_state VARCHAR(20),
    created_at TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp()
);

CREATE INDEX hamyon_v2_event_history
ON hamyon_v2_events(payment_id, id);

COMMIT;