BEGIN;

ALTER TABLE public.hamyon_payment_attempts
    ADD COLUMN provider_cancelled_at timestamptz;

ALTER TABLE public.hamyon_payment_attempts
    ADD CONSTRAINT hamyon_provider_cancelled_check
    CHECK (
        provider_cancelled_at IS NULL
        OR (
            provider_status IS NOT DISTINCT FROM 'cancel'
            AND provider_payment_id IS NOT NULL
            AND provider_created_at IS NOT NULL
            AND provider_paid_at IS NULL
            AND provider_cancelled_at >= provider_created_at
        )
    );

COMMIT;