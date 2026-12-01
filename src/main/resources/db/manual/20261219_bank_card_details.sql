BEGIN;

ALTER TABLE public.payment_bank_cards
    ADD COLUMN IF NOT EXISTS holder_name varchar(150),
    ADD COLUMN IF NOT EXISTS card_currency varchar(8),
    ADD COLUMN IF NOT EXISTS card_country varchar(2),
    ADD COLUMN IF NOT EXISTS card_minimum_amount numeric(19,2),
    ADD COLUMN IF NOT EXISTS card_maximum_amount numeric(19,2),
    ADD COLUMN IF NOT EXISTS card_instruction_uz varchar(1000),
    ADD COLUMN IF NOT EXISTS card_instruction_ru varchar(1000);

ALTER TABLE public.payment_bank_cards
    DROP CONSTRAINT IF EXISTS payment_bank_cards_currency_fk,
    ADD CONSTRAINT payment_bank_cards_currency_fk FOREIGN KEY (card_currency) REFERENCES public.currencies(code),
    DROP CONSTRAINT IF EXISTS payment_bank_cards_details_check,
    ADD CONSTRAINT payment_bank_cards_details_check CHECK (
        (holder_name IS NULL AND card_currency IS NULL AND card_country IS NULL)
        OR (holder_name IS NOT NULL AND btrim(holder_name) <> '' AND card_currency IS NOT NULL
            AND card_country IS NOT NULL AND card_country ~ '^[A-Z]{2}$')
    ),
    DROP CONSTRAINT IF EXISTS payment_bank_cards_limits_check,
    ADD CONSTRAINT payment_bank_cards_limits_check CHECK (
        (card_minimum_amount IS NULL OR (card_minimum_amount > 0 AND card_minimum_amount <> 'NaN'))
        AND (card_maximum_amount IS NULL OR (card_maximum_amount > 0 AND card_maximum_amount <> 'NaN'))
        AND (card_minimum_amount IS NULL OR card_maximum_amount IS NULL OR card_minimum_amount <= card_maximum_amount)
    );

ALTER TABLE public.payments
    ADD COLUMN IF NOT EXISTS card_bank_name varchar(150),
    ADD COLUMN IF NOT EXISTS card_label_snapshot varchar(100),
    ADD COLUMN IF NOT EXISTS holder_name varchar(150),
    ADD COLUMN IF NOT EXISTS card_currency varchar(8),
    ADD COLUMN IF NOT EXISTS card_country varchar(2),
    ADD COLUMN IF NOT EXISTS card_minimum_amount numeric(19,2),
    ADD COLUMN IF NOT EXISTS card_maximum_amount numeric(19,2),
    ADD COLUMN IF NOT EXISTS card_instruction_uz varchar(1000),
    ADD COLUMN IF NOT EXISTS card_instruction_ru varchar(1000);

COMMIT;
