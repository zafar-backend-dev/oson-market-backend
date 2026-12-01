BEGIN;

ALTER TABLE public.payment_methods DROP CONSTRAINT IF EXISTS payment_methods_code_check;
ALTER TABLE public.payment_methods ADD CONSTRAINT payment_methods_code_check CHECK (code IN ('VISA', 'MASTERCARD', 'HUMO', 'UZCARD', 'CASH', 'TEST'));

ALTER TABLE public.users
    ADD COLUMN IF NOT EXISTS reviewer_test_account boolean NOT NULL DEFAULT false;

ALTER TABLE public.orders
    ADD COLUMN IF NOT EXISTS reviewer_test_order boolean NOT NULL DEFAULT false;

CREATE INDEX IF NOT EXISTS idx_orders_reviewer_test_user_placed
    ON public.orders (user_id, placed_at DESC)
    WHERE reviewer_test_order IS TRUE;

CREATE TABLE IF NOT EXISTS public.reviewer_test_events (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         uuid NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    order_id        uuid NOT NULL REFERENCES public.orders(id) ON DELETE CASCADE,
    event_type      varchar(32) NOT NULL CHECK (event_type IN (
        'PAYMENT_REVIEW', 'PAYMENT_APPROVED', 'REFUND_REQUESTED',
        'REFUND_APPROVED', 'REFUND_REJECTED', 'REFUND_CONFIRMED'
    )),
    amount          numeric(19,2) NOT NULL CHECK (amount >= 0),
    currency        varchar(8) NOT NULL,
    note            varchar(500),
    created_at      timestamptz NOT NULL DEFAULT current_timestamp,
    CONSTRAINT reviewer_test_events_order_fk
        FOREIGN KEY (order_id) REFERENCES public.orders(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_reviewer_test_events_owner_order
    ON public.reviewer_test_events (user_id, order_id, created_at DESC);

INSERT INTO public.payment_methods
    (code, name_uz, name_ru, is_enabled, sort_order, created_at, updated_at)
VALUES
    ('TEST', 'Sinov to‘lovi', 'Тестовый платеж', false, 1000, current_timestamp, current_timestamp)
ON CONFLICT (code) DO NOTHING;

COMMIT;
