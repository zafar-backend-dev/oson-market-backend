BEGIN;

ALTER TABLE public.payment_proofs
    ADD COLUMN IF NOT EXISTS finalized_at timestamptz;

ALTER TABLE public.payment_status_history
    DROP CONSTRAINT IF EXISTS payment_status_history_old_status_check,
    ADD CONSTRAINT payment_status_history_old_status_check CHECK (
        old_status IN ('DRAFT', 'SUBMITTED', 'UNDER_REVIEW', 'APPROVED', 'REJECTED', 'CANCELLED')
    );

COMMIT;
