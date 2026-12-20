BEGIN;

SET CONSTRAINTS ALL IMMEDIATE;

ALTER TABLE payments
    ADD COLUMN hamyon_attempt_id UUID UNIQUE
        REFERENCES hamyon_v2_payments(id);

ALTER TABLE payments
    DROP CONSTRAINT payment_electronic_system_matches_method;

ALTER TABLE payments
    ADD CONSTRAINT payment_electronic_system_matches_method
    CHECK (
        CASE
            WHEN payment_method_code IN ('CASH', 'TEST')
                THEN electronic_system IS NULL
                     AND hamyon_attempt_id IS NULL
            WHEN electronic_system = 'HAMYON_API'
                THEN payment_method_code IN ('UZCARD', 'HUMO')
                     AND hamyon_attempt_id IS NOT NULL
            ELSE electronic_system IS NOT NULL
                 AND electronic_system = 'SCREENSHOT'
                 AND hamyon_attempt_id IS NULL
        END
    );

ALTER TABLE payments
    DROP CONSTRAINT payments_check2;

ALTER TABLE payments
    ADD CONSTRAINT payments_review_actor_check
    CHECK (
        status NOT IN ('APPROVED', 'REJECTED')
        OR (
            reviewed_at IS NOT NULL
            AND (
                reviewed_by_user_id IS NOT NULL
                OR (
                    status = 'APPROVED'
                    AND electronic_system IS NOT DISTINCT FROM 'HAMYON_API'
                    AND hamyon_attempt_id IS NOT NULL
                )
            )
        )
    );

ALTER TABLE payment_transactions
    ADD COLUMN confirmation_source VARCHAR(20)
        NOT NULL DEFAULT 'ADMIN';

ALTER TABLE payment_transactions
    ADD COLUMN hamyon_attempt_id UUID UNIQUE
        REFERENCES hamyon_v2_payments(id);

ALTER TABLE payment_transactions
    ALTER COLUMN confirmed_by_user_id DROP NOT NULL;

ALTER TABLE payment_transactions
    ADD CONSTRAINT payment_transaction_confirmation_source_check
    CHECK (
        (
            confirmation_source = 'ADMIN'
            AND confirmed_by_user_id IS NOT NULL
            AND hamyon_attempt_id IS NULL
        )
        OR (
            confirmation_source = 'HAMYON_API'
            AND confirmed_by_user_id IS NULL
            AND hamyon_attempt_id IS NOT NULL
            AND kind = 'PAYMENT_CAPTURE'
            AND destination_account_id IS NOT NULL
            AND bank_posted_at IS NOT NULL
            AND bank_reference_hmac IS NULL
        )
    );

CREATE FUNCTION validate_hamyon_v2_capture()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = pg_catalog, public
AS $$
BEGIN
    IF NEW.confirmation_source <> 'HAMYON_API' THEN
        IF NEW.kind = 'PAYMENT_CAPTURE'
           AND EXISTS (
               SELECT 1
               FROM public.payments p
               WHERE p.id = NEW.payment_id
                 AND p.electronic_system = 'HAMYON_API'
           ) THEN
            RAISE EXCEPTION 'Hamyon capture source mismatch';
        END IF;

        RETURN NEW;
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM public.hamyon_v2_payments h
        JOIN public.payments p
          ON p.hamyon_attempt_id = h.id
        JOIN public.orders o
          ON o.id = h.order_id
        WHERE h.id = NEW.hamyon_attempt_id
          AND p.id = NEW.payment_id
          AND p.order_id = h.order_id
          AND p.electronic_system = 'HAMYON_API'
          AND p.requested_amount = h.amount
          AND p.destination_account_id = h.destination_account_id
          AND NEW.destination_account_id = h.destination_account_id
          AND NEW.amount = h.amount
          AND NEW.currency = h.currency
          AND p.currency = h.currency
          AND h.state = 'PAID'
          AND h.provider_status = 'paid'
          AND h.provider_payment_id IS NOT NULL
          AND h.provider_paid_at IS NOT NULL
          AND h.provider_paid_at < h.expires_at
          AND NEW.bank_posted_at = h.provider_paid_at
          AND NOT h.reconciliation_required
          AND NOT o.reviewer_test_order
    ) THEN
        RAISE EXCEPTION 'Hamyon capture validation failed'
            USING ERRCODE = '23514';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER validate_hamyon_v2_capture_trigger
BEFORE INSERT ON payment_transactions
FOR EACH ROW
EXECUTE FUNCTION validate_hamyon_v2_capture();

COMMIT;