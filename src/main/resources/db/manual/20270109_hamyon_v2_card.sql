BEGIN;

ALTER TABLE hamyon_v2_payments
    ADD COLUMN bank_card_id UUID
        REFERENCES payment_bank_cards(id);

ALTER TABLE hamyon_v2_payments
    ADD CONSTRAINT hamyon_v2_card_required
    CHECK (
        state NOT IN ('CREATING', 'PENDING', 'PAID', 'CONFIRMED')
        OR bank_card_id IS NOT NULL
    );

CREATE FUNCTION guard_hamyon_v2_card_identity()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = pg_catalog, public
AS $$
BEGIN
    IF OLD.bank_card_id IS NOT NULL
       AND NEW.bank_card_id IS DISTINCT FROM OLD.bank_card_id THEN
        RAISE EXCEPTION 'Hamyon payment card is immutable'
            USING ERRCODE = '55000';
    END IF;

    IF NEW.bank_card_id IS NOT NULL
       AND NOT EXISTS (
           SELECT 1
           FROM public.payment_bank_cards c
           WHERE c.id = NEW.bank_card_id
             AND c.destination_account_id = NEW.destination_account_id
       ) THEN
        RAISE EXCEPTION 'Hamyon destination account mismatch'
            USING ERRCODE = '23514';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER guard_hamyon_v2_card_identity_trigger
BEFORE UPDATE ON hamyon_v2_payments
FOR EACH ROW
EXECUTE FUNCTION guard_hamyon_v2_card_identity();

COMMIT;