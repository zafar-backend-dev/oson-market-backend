BEGIN;

ALTER TABLE public.reviewer_test_events
ADD COLUMN IF NOT EXISTS payment_id uuid
REFERENCES public.payments(id) ON DELETE CASCADE;

CREATE UNIQUE INDEX IF NOT EXISTS
idx_reviewer_payment_event_unique
ON public.reviewer_test_events(payment_id, event_type)
WHERE payment_id IS NOT NULL;

ROLLBACK;
