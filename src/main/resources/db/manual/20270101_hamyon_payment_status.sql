BEGIN;

ALTER TABLE public.electronic_payment_settings
    ADD COLUMN next_status_http_at timestamptz NOT NULL DEFAULT '-infinity';

ALTER TABLE public.hamyon_payment_attempts
    ADD COLUMN provider_expires_at timestamptz,
    ADD COLUMN provider_expires_in integer CHECK (provider_expires_in > 0),
    ADD COLUMN provider_status varchar(8) CHECK (provider_status IN ('pending','paid','cancel')),
    ADD COLUMN provider_created_at timestamptz,
    ADD COLUMN provider_paid_at timestamptz,
    ADD COLUMN next_status_poll_at timestamptz NOT NULL DEFAULT now(),
    ADD COLUMN status_poll_token uuid,
    ADD COLUMN status_poll_until timestamptz,
    ADD COLUMN status_failures integer NOT NULL DEFAULT 0 CHECK (status_failures >= 0),
    ADD COLUMN status_problem varchar(32),
    ADD COLUMN status_poll_stopped boolean NOT NULL DEFAULT false,
    ADD CONSTRAINT hamyon_status_poll_lease_check CHECK ((status_poll_token IS NULL) = (status_poll_until IS NULL)),
    ADD CONSTRAINT hamyon_status_provider_times_check CHECK (
        (provider_status IS NULL) = (provider_created_at IS NULL)
        AND (provider_paid_at IS NULL OR (provider_status = 'paid' AND provider_paid_at >= provider_created_at))
        AND (provider_status IS DISTINCT FROM 'paid' OR provider_paid_at IS NOT NULL)
    );

UPDATE public.hamyon_payment_attempts SET provider_expires_at = expires_at
WHERE expires_at IS NOT NULL;

CREATE INDEX hamyon_status_poll_due ON public.hamyon_payment_attempts(next_status_poll_at, queue_seq)
    WHERE provider_payment_id IS NOT NULL AND state IN ('OPEN','REVIEW')
      AND NOT status_poll_stopped;

COMMIT;
