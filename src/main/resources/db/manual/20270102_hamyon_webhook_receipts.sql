BEGIN;

ALTER TABLE public.hamyon_payment_attempts
    ADD COLUMN prepare_payment_id varchar(128),
    ADD COLUMN prepare_received_at timestamptz,
    ADD COLUMN complete_received_at timestamptz,
    ADD COLUMN status_webhook_due boolean NOT NULL DEFAULT false,
    ADD CONSTRAINT hamyon_prepare_receipt_check CHECK (
        (prepare_payment_id IS NULL) = (prepare_received_at IS NULL)
        AND (provider_payment_id IS NULL OR prepare_payment_id IS NULL OR provider_payment_id = prepare_payment_id)
    ),
    ADD CONSTRAINT hamyon_complete_receipt_check CHECK (NOT status_webhook_due OR complete_received_at IS NOT NULL);

CREATE UNIQUE INDEX hamyon_prepare_payment_id_key ON public.hamyon_payment_attempts(prepare_payment_id)
    WHERE prepare_payment_id IS NOT NULL;

COMMIT;
