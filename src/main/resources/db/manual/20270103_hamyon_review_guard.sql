BEGIN;

-- A future migration must introduce verified bank attribution before opening either terminal transition.
ALTER TABLE public.hamyon_payment_attempts
    ADD CONSTRAINT hamyon_bank_attribution_required
    CHECK (state NOT IN ('CONFIRMED', 'RELEASED'));

CREATE INDEX hamyon_admin_review_queue ON public.hamyon_payment_attempts(queue_seq)
    WHERE state IN ('REVIEW', 'UNKNOWN', 'CREATING');

COMMIT;
