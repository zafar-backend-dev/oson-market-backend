BEGIN;
ALTER TABLE public.refunds
    ADD COLUMN IF NOT EXISTS reason_detail varchar(500),
    ADD COLUMN IF NOT EXISTS bank_reference_hmac bytea CHECK (octet_length(bank_reference_hmac) = 32);
CREATE UNIQUE INDEX IF NOT EXISTS refunds_bank_reference_once
    ON public.refunds(bank_reference_hmac) WHERE bank_reference_hmac IS NOT NULL;
COMMIT;
