BEGIN;

CREATE TABLE IF NOT EXISTS public.electronic_payment_settings
(
    id
    smallint
    PRIMARY
    KEY
    CHECK
(
    id =
    1
),
    active_system varchar
(
    20
) NOT NULL
    CHECK
(
    active_system
    IN
(
    'SCREENSHOT',
    'HAMYON_API',
    'MERCHANT'
)),
    CONSTRAINT electronic_payment_integration_ready CHECK
(
    active_system =
    'SCREENSHOT'
),
    hamyon_card_id uuid REFERENCES public.payment_bank_cards
(
    id
),
    hamyon_shop_id varchar
(
    100
),
    hamyon_shop_key_encrypted bytea,
    CONSTRAINT hamyon_configuration_complete CHECK
(
(
    hamyon_card_id
    IS
    NULL
    AND
    hamyon_shop_id
    IS
    NULL
    AND
    hamyon_shop_key_encrypted
    IS
    NULL
)
    OR
(
    hamyon_card_id
    IS
    NOT
    NULL
    AND
    hamyon_shop_id
    IS
    NOT
    NULL
    AND
    btrim
(
    hamyon_shop_id
) <> ''
    AND hamyon_shop_key_encrypted IS NOT NULL AND octet_length
(
    hamyon_shop_key_encrypted
) > 29)
    )
    );

-- A previous Hibernate update can have created the table without these protections.
ALTER TABLE public.electronic_payment_settings
    ALTER COLUMN active_system SET NOT NULL;
DO
$guards$
BEGIN
    IF
NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid = 'public.electronic_payment_settings'::regclass AND conname = 'electronic_payment_settings_id_check') THEN
ALTER TABLE public.electronic_payment_settings
    ADD CONSTRAINT electronic_payment_settings_id_check CHECK (id = 1);
END IF;
    IF
NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid = 'public.electronic_payment_settings'::regclass AND conname = 'electronic_payment_integration_ready') THEN
ALTER TABLE public.electronic_payment_settings
    ADD CONSTRAINT electronic_payment_integration_ready CHECK (active_system = 'SCREENSHOT');
END IF;
    IF
NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid = 'public.electronic_payment_settings'::regclass AND conname = 'electronic_payment_settings_hamyon_card_id_fkey') THEN
ALTER TABLE public.electronic_payment_settings
    ADD CONSTRAINT electronic_payment_settings_hamyon_card_id_fkey
        FOREIGN KEY (hamyon_card_id) REFERENCES public.payment_bank_cards (id);
END IF;
    IF
NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid = 'public.electronic_payment_settings'::regclass AND conname = 'hamyon_configuration_complete') THEN
ALTER TABLE public.electronic_payment_settings
    ADD CONSTRAINT hamyon_configuration_complete CHECK (
        (hamyon_card_id IS NULL AND hamyon_shop_id IS NULL AND hamyon_shop_key_encrypted IS NULL)
            OR (hamyon_card_id IS NOT NULL AND hamyon_shop_id IS NOT NULL AND btrim(hamyon_shop_id) <> ''
            AND hamyon_shop_key_encrypted IS NOT NULL AND octet_length(hamyon_shop_key_encrypted) > 29)
        );
END IF;
END
$guards$;

INSERT INTO public.electronic_payment_settings (id, active_system)
VALUES (1, 'SCREENSHOT') ON CONFLICT (id) DO NOTHING;

INSERT INTO public.payment_methods (code, name_uz, name_ru, is_enabled, sort_order)
VALUES ('CASH', 'Naqd pul', 'Наличные', true, 50) ON CONFLICT (code) DO
UPDATE SET is_enabled = true, updated_at = now()
WHERE NOT payment_methods.is_enabled;

DO
$cash$
BEGIN
    IF
NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid = 'public.payment_methods'::regclass AND conname = 'payment_cash_always_enabled') THEN
ALTER TABLE public.payment_methods
    ADD CONSTRAINT payment_cash_always_enabled CHECK (code <> 'CASH' OR is_enabled);
END IF;
END
$cash$;

ALTER TABLE public.payments
    ADD COLUMN IF NOT EXISTS electronic_system varchar (20);

-- ADD COLUMN holds ACCESS EXCLUSIVE until COMMIT. Only this backfill may
-- populate the new field on captured rows; the original guard is restored
-- before releasing the lock. All other columns still pass the original guard.
DO
$migration$
DECLARE
original_guard text := pg_get_functiondef('public.guard_captured_payment_identity()'::regprocedure);
    marker
constant text := 'IF NEW IS DISTINCT FROM OLD AND (';
    migration_guard
text;
BEGIN
    IF
strpos(original_guard, marker) = 0 THEN
        RAISE EXCEPTION 'Unexpected captured payment guard definition';
END IF;
    migration_guard
:= replace(original_guard, marker, $guard$
    IF OLD.electronic_system IS NULL AND NEW.electronic_system = 'SCREENSHOT'
       AND OLD.payment_method_code IN ('VISA', 'MASTERCARD', 'UZCARD', 'HUMO')
       AND (to_jsonb(OLD) - 'electronic_system') = (to_jsonb(NEW) - 'electronic_system') THEN
        RETURN NEW;
    END IF;
    IF NEW IS DISTINCT FROM OLD AND ($guard$);
    EXECUTE migration_guard;
    UPDATE public.payments
    SET electronic_system = 'SCREENSHOT'
    WHERE electronic_system IS NULL AND payment_method_code IN ('VISA', 'MASTERCARD', 'UZCARD', 'HUMO');
    EXECUTE original_guard;
END
$migration$;

-- Run the existing deferred payment checks before altering the populated table.
SET CONSTRAINTS ALL IMMEDIATE;

ALTER TABLE public.payments ADD CONSTRAINT payment_electronic_system_matches_method CHECK (
    CASE
        WHEN payment_method_code IN ('CASH', 'TEST') THEN electronic_system IS NULL
        ELSE electronic_system IS NOT NULL AND electronic_system = 'SCREENSHOT'
    END
);

COMMIT;
