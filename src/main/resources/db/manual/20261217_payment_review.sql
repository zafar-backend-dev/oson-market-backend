BEGIN;
ALTER TABLE public.payments ADD COLUMN IF NOT EXISTS decision_note varchar(1000);
ALTER TABLE public.payment_transactions
    ADD COLUMN IF NOT EXISTS encrypted_bank_reference bytea,
    ADD COLUMN IF NOT EXISTS verification_note varchar(1000);
COMMIT;
