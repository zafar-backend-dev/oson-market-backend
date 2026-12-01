BEGIN;

ALTER TABLE public.payments
    ALTER COLUMN submitted_at DROP NOT NULL,
    ALTER COLUMN submitted_at DROP DEFAULT,
    DROP CONSTRAINT IF EXISTS payments_status_check,
    ADD CONSTRAINT payments_status_check CHECK (
        status IN ('DRAFT', 'SUBMITTED', 'UNDER_REVIEW', 'APPROVED', 'REJECTED', 'CANCELLED')
    ),
    DROP CONSTRAINT IF EXISTS payments_submission_time_check,
    ADD CONSTRAINT payments_submission_time_check CHECK (
        (status <> 'DRAFT' OR submitted_at IS NULL)
        AND (status IN ('DRAFT', 'CANCELLED') OR submitted_at IS NOT NULL)
    ),
    ADD COLUMN IF NOT EXISTS prepared_at timestamptz;

ALTER TABLE public.payments
    DROP CONSTRAINT IF EXISTS payments_draft_prepared_check,
    ADD CONSTRAINT payments_draft_prepared_check CHECK (status <> 'DRAFT' OR prepared_at IS NOT NULL);

COMMIT;
