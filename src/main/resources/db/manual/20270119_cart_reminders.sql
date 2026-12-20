BEGIN;

CREATE TABLE IF NOT EXISTS public.customer_cart_reminder_settings (
    user_id UUID PRIMARY KEY
        REFERENCES public.users(id) ON DELETE CASCADE,

    enabled BOOLEAN NOT NULL DEFAULT TRUE,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.cart_reminder_settings (
    id SMALLINT PRIMARY KEY CHECK (id = 1),

    enabled BOOLEAN NOT NULL DEFAULT FALSE,

    interval_minutes INTEGER NOT NULL DEFAULT 30
        CHECK (interval_minutes BETWEEN 30 AND 1440),

    daily_limit INTEGER NOT NULL DEFAULT 0
        CHECK (daily_limit BETWEEN 0 AND 48),

    quiet_hours_enabled BOOLEAN NOT NULL DEFAULT FALSE,

    quiet_start TIME NOT NULL DEFAULT '22:00',

    quiet_end TIME NOT NULL DEFAULT '09:00',

    timezone VARCHAR(64) NOT NULL DEFAULT 'Asia/Tashkent',

    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO public.cart_reminder_settings (id)
VALUES (1)
ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS public.customer_cart_states (
    user_id UUID PRIMARY KEY
        REFERENCES public.users(id) ON DELETE CASCADE,

    items JSONB NOT NULL DEFAULT '[]'::JSONB
        CHECK (jsonb_typeof(items) = 'array'),

    total_quantity INTEGER NOT NULL DEFAULT 0
        CHECK (total_quantity BETWEEN 0 AND 4950),

    revision BIGINT NOT NULL DEFAULT 0
        CHECK (revision >= 0),

    language VARCHAR(2) NOT NULL DEFAULT 'uz'
        CHECK (language IN ('uz', 'ru')),

    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    next_reminder_at TIMESTAMPTZ,

    last_reminder_at TIMESTAMPTZ,

    CHECK (
        (total_quantity = 0 AND jsonb_array_length(items) = 0
            AND next_reminder_at IS NULL)
        OR
        (total_quantity > 0 AND jsonb_array_length(items) BETWEEN 1 AND 50)
    )
);

CREATE INDEX IF NOT EXISTS idx_cart_reminders_due
ON public.customer_cart_states(next_reminder_at)
WHERE total_quantity > 0
AND next_reminder_at IS NOT NULL;

CREATE TABLE IF NOT EXISTS public.cart_reminder_events (
    id UUID PRIMARY KEY,

    user_id UUID NOT NULL
        REFERENCES public.users(id) ON DELETE CASCADE,

    scheduled_at TIMESTAMPTZ NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    sent_at TIMESTAMPTZ,

    status VARCHAR(16) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN (
            'PENDING',
            'PROCESSING',
            'ACCEPTED',
            'FAILED',
            'CANCELLED'
        )),

    attempts INTEGER NOT NULL DEFAULT 0
        CHECK (attempts >= 0),

    read_at TIMESTAMPTZ,

    UNIQUE (user_id, scheduled_at)
);

CREATE INDEX IF NOT EXISTS idx_cart_reminder_events_user
ON public.cart_reminder_events(user_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_cart_reminder_events_pending
ON public.cart_reminder_events(scheduled_at)
WHERE status = 'PENDING';

COMMIT;