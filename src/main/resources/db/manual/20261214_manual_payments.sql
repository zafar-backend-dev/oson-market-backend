BEGIN;
SET LOCAL search_path = public, pg_catalog;
SELECT pg_advisory_xact_lock(20261214, 211);

DO $migration$
BEGIN
    IF to_regprocedure('public.reject_payment_history_mutation()') IS NOT NULL THEN
        IF (SELECT count(*) FROM pg_tables WHERE schemaname = 'public' AND tablename IN (
            'payment_methods', 'payment_bank_cards', 'order_payment_terms', 'payments',
            'payment_proofs', 'payment_transactions', 'payment_status_history', 'refunds',
            'refund_status_history', 'payment_receipts'
        )) <> 10 THEN
            RAISE EXCEPTION 'Incomplete payment schema';
        END IF;
        RETURN;
    END IF;

    CREATE TABLE payment_methods (
        id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
        code varchar(30) NOT NULL UNIQUE CHECK (code IN ('VISA','MASTERCARD','HUMO','UZCARD','CASH')),
        name_uz varchar(100) NOT NULL,
        name_ru varchar(100) NOT NULL,
        is_enabled boolean NOT NULL DEFAULT false,
        sort_order integer NOT NULL DEFAULT 0,
        created_at timestamptz NOT NULL DEFAULT now(),
        updated_at timestamptz NOT NULL DEFAULT now(),
        UNIQUE (id, code)
    );

    CREATE TABLE payment_bank_cards (
        id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
        payment_method_id uuid NOT NULL REFERENCES payment_methods(id),
        bank_name varchar(150) NOT NULL,
        card_label varchar(100) NOT NULL,
        pan_ciphertext bytea NOT NULL CHECK (octet_length(pan_ciphertext) > 16),
        pan_nonce bytea NOT NULL CHECK (octet_length(pan_nonce) = 12),
        key_version integer NOT NULL CHECK (key_version > 0),
        pan_last4 varchar(4) NOT NULL CHECK (pan_last4 ~ '^[0-9]{4}$'),
        pan_hmac bytea NOT NULL UNIQUE CHECK (octet_length(pan_hmac) = 32),
        destination_account_id uuid NOT NULL,
        active boolean NOT NULL DEFAULT true,
        created_at timestamptz NOT NULL DEFAULT now(),
        retired_at timestamptz,
        CHECK (retired_at IS NULL OR (NOT active AND retired_at >= created_at)),
        UNIQUE (key_version, pan_nonce),
        UNIQUE (id, payment_method_id, destination_account_id)
    );

    CREATE TABLE order_payment_terms (
        order_id uuid PRIMARY KEY REFERENCES orders(id),
        amount_due numeric(19,2) NOT NULL CHECK (amount_due > 0 AND amount_due <> 'NaN'),
        currency varchar(8) NOT NULL REFERENCES currencies(code),
        locked_at timestamptz NOT NULL DEFAULT now(),
        UNIQUE (order_id, currency)
    );

    CREATE TABLE payments (
        id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
        order_id uuid NOT NULL,
        payment_method_id uuid NOT NULL,
        payment_method_code varchar(30) NOT NULL,
        bank_card_id uuid,
        destination_account_id uuid,
        requested_amount numeric(19,2) NOT NULL CHECK (requested_amount > 0 AND requested_amount <> 'NaN'),
        currency varchar(8) NOT NULL,
        status varchar(20) NOT NULL DEFAULT 'SUBMITTED'
            CHECK (status IN ('SUBMITTED','UNDER_REVIEW','APPROVED','REJECTED','CANCELLED')),
        idempotency_key uuid NOT NULL,
        submitted_at timestamptz NOT NULL DEFAULT now(),
        reviewed_at timestamptz,
        reviewed_by_user_id uuid,
        rejection_reason_code varchar(64),
        FOREIGN KEY (order_id, currency) REFERENCES order_payment_terms(order_id, currency),
        FOREIGN KEY (payment_method_id, payment_method_code) REFERENCES payment_methods(id, code),
        FOREIGN KEY (bank_card_id, payment_method_id, destination_account_id)
            REFERENCES payment_bank_cards(id, payment_method_id, destination_account_id),
        CHECK ((bank_card_id IS NULL) = (destination_account_id IS NULL)),
        CHECK ((payment_method_code = 'CASH') = (bank_card_id IS NULL)),
        CHECK (status NOT IN ('APPROVED','REJECTED') OR
            (reviewed_at IS NOT NULL AND reviewed_by_user_id IS NOT NULL)),
        CHECK (status <> 'REJECTED' OR nullif(btrim(rejection_reason_code), '') IS NOT NULL),
        UNIQUE (order_id, idempotency_key),
        UNIQUE (id, currency)
    );

    CREATE TABLE payment_proofs (
        id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
        payment_id uuid NOT NULL UNIQUE REFERENCES payments(id),
        encrypted_content bytea,
        content_sha256 bytea NOT NULL CHECK (octet_length(content_sha256) = 32),
        mime_type varchar(64) NOT NULL CHECK (mime_type IN ('image/png','image/jpeg','image/webp')),
        size_bytes integer NOT NULL CHECK (size_bytes > 0),
        uploaded_at timestamptz NOT NULL DEFAULT now(),
        purge_after timestamptz,
        purged_at timestamptz,
        CHECK ((encrypted_content IS NULL) = (purged_at IS NOT NULL))
    );

    CREATE TABLE payment_transactions (
        id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
        payment_id uuid NOT NULL,
        kind varchar(20) NOT NULL CHECK (kind IN ('PAYMENT_CAPTURE','REFUND_PAYOUT','REVERSAL')),
        amount numeric(19,2) NOT NULL CHECK (amount > 0 AND amount <> 'NaN'),
        currency varchar(8) NOT NULL,
        destination_account_id uuid,
        bank_reference_hmac bytea CHECK (octet_length(bank_reference_hmac) = 32),
        related_transaction_id uuid,
        refund_id uuid,
        confirmed_by_user_id uuid NOT NULL,
        bank_posted_at timestamptz,
        recorded_at timestamptz NOT NULL DEFAULT now(),
        idempotency_key uuid NOT NULL UNIQUE,
        FOREIGN KEY (payment_id, currency) REFERENCES payments(id, currency),
        UNIQUE (id, payment_id, currency),
        UNIQUE (id, payment_id, currency, kind),
        FOREIGN KEY (related_transaction_id, payment_id, currency)
            REFERENCES payment_transactions(id, payment_id, currency),
        CHECK (related_transaction_id IS DISTINCT FROM id),
        CHECK (bank_reference_hmac IS NULL OR destination_account_id IS NOT NULL),
        CHECK ((kind = 'REFUND_PAYOUT') = (refund_id IS NOT NULL)),
        CHECK ((kind = 'PAYMENT_CAPTURE') = (related_transaction_id IS NULL))
    );

    CREATE TABLE refunds (
        id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
        capture_transaction_id uuid NOT NULL,
        payment_id uuid NOT NULL,
        capture_kind varchar(20) GENERATED ALWAYS AS ('PAYMENT_CAPTURE'::varchar) STORED,
        amount numeric(19,2) NOT NULL CHECK (amount > 0 AND amount <> 'NaN'),
        currency varchar(8) NOT NULL,
        status varchar(20) NOT NULL DEFAULT 'REQUESTED'
            CHECK (status IN ('REQUESTED','APPROVED','CONFIRMED','REJECTED','CANCELLED')),
        reason_code varchar(64) NOT NULL CHECK (btrim(reason_code) <> ''),
        requested_at timestamptz NOT NULL DEFAULT now(),
        confirmed_at timestamptz,
        reviewed_by_user_id uuid,
        idempotency_key uuid NOT NULL,
        FOREIGN KEY (capture_transaction_id, payment_id, currency, capture_kind)
            REFERENCES payment_transactions(id, payment_id, currency, kind),
        CHECK (status <> 'CONFIRMED' OR (confirmed_at IS NOT NULL AND reviewed_by_user_id IS NOT NULL)),
        UNIQUE (capture_transaction_id, idempotency_key),
        UNIQUE (id, capture_transaction_id, payment_id, currency, amount)
    );

    ALTER TABLE payment_transactions ADD CONSTRAINT payment_transactions_refund_fk
        FOREIGN KEY (refund_id, related_transaction_id, payment_id, currency, amount)
        REFERENCES refunds(id, capture_transaction_id, payment_id, currency, amount);

    CREATE TABLE payment_status_history (
        id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
        payment_id uuid NOT NULL REFERENCES payments(id),
        old_status varchar(20) CHECK (old_status IN ('SUBMITTED','UNDER_REVIEW','APPROVED','REJECTED','CANCELLED')),
        new_status varchar(20) NOT NULL CHECK (new_status IN ('SUBMITTED','UNDER_REVIEW','APPROVED','REJECTED','CANCELLED')),
        actor_user_id uuid,
        actor_role varchar(20) NOT NULL CHECK (actor_role IN ('USER','ADMIN','SYSTEM')),
        reason_code varchar(64),
        created_at timestamptz NOT NULL DEFAULT now(),
        CHECK (old_status IS DISTINCT FROM new_status)
    );

    CREATE TABLE refund_status_history (
        id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
        refund_id uuid NOT NULL REFERENCES refunds(id),
        old_status varchar(20) CHECK (old_status IN ('REQUESTED','APPROVED','CONFIRMED','REJECTED','CANCELLED')),
        new_status varchar(20) NOT NULL CHECK (new_status IN ('REQUESTED','APPROVED','CONFIRMED','REJECTED','CANCELLED')),
        actor_user_id uuid,
        actor_role varchar(20) NOT NULL CHECK (actor_role IN ('USER','ADMIN','SYSTEM')),
        reason_code varchar(64),
        created_at timestamptz NOT NULL DEFAULT now(),
        CHECK (old_status IS DISTINCT FROM new_status)
    );

    CREATE TABLE payment_receipts (
        id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
        transaction_id uuid NOT NULL REFERENCES payment_transactions(id),
        receipt_number varchar(80) NOT NULL UNIQUE CHECK (btrim(receipt_number) <> ''),
        document_type varchar(24) NOT NULL CHECK (document_type IN ('INTERNAL_PAYMENT','INTERNAL_REFUND','INTERNAL_REVERSAL')),
        encrypted_pdf bytea NOT NULL CHECK (octet_length(encrypted_pdf) > 0),
        content_sha256 bytea NOT NULL CHECK (octet_length(content_sha256) = 32),
        issued_at timestamptz NOT NULL DEFAULT now(),
        UNIQUE (transaction_id, document_type)
    );

    CREATE INDEX payment_bank_cards_active_method_idx ON payment_bank_cards(payment_method_id) WHERE active;
    CREATE INDEX payments_review_idx ON payments(status, submitted_at);
    CREATE INDEX payments_method_idx ON payments(payment_method_id);
    CREATE INDEX payments_card_idx ON payments(bank_card_id) WHERE bank_card_id IS NOT NULL;
    CREATE INDEX payment_proofs_digest_idx ON payment_proofs(content_sha256);
    CREATE INDEX payment_proofs_purge_idx ON payment_proofs(purge_after) WHERE purged_at IS NULL;
    CREATE INDEX payment_transactions_recorded_idx ON payment_transactions(recorded_at, id);
    CREATE INDEX payment_transactions_related_idx ON payment_transactions(related_transaction_id);
    CREATE UNIQUE INDEX payment_transactions_capture_once ON payment_transactions(payment_id) WHERE kind = 'PAYMENT_CAPTURE';
    CREATE UNIQUE INDEX payment_transactions_refund_once ON payment_transactions(refund_id) WHERE refund_id IS NOT NULL;
    CREATE UNIQUE INDEX payment_transactions_reversal_once ON payment_transactions(related_transaction_id) WHERE kind = 'REVERSAL';
    CREATE UNIQUE INDEX payment_transactions_bank_reference_once
        ON payment_transactions(destination_account_id, bank_reference_hmac) WHERE bank_reference_hmac IS NOT NULL;
    CREATE INDEX refunds_queue_idx ON refunds(status, requested_at);
    CREATE INDEX payment_status_history_timeline_idx ON payment_status_history(payment_id, created_at, id);
    CREATE INDEX refund_status_history_timeline_idx ON refund_status_history(refund_id, created_at, id);

    CREATE FUNCTION public.reject_payment_history_mutation() RETURNS trigger
        LANGUAGE plpgsql AS $guard$
        BEGIN
            RAISE EXCEPTION 'Mutation forbidden on financial records in %', TG_TABLE_NAME USING ERRCODE = '55000';
        END
        $guard$;

    CREATE FUNCTION public.validate_payment_capture_account() RETURNS trigger
        LANGUAGE plpgsql SET search_path = pg_catalog, public AS $capture$
        BEGIN
            IF NEW.kind = 'PAYMENT_CAPTURE' AND NEW.destination_account_id IS DISTINCT FROM
                (SELECT p.destination_account_id FROM public.payments p WHERE p.id = NEW.payment_id) THEN
                RAISE EXCEPTION 'Capture account must match the payment account' USING ERRCODE = '23514';
            END IF;
            RETURN NEW;
        END
        $capture$;

    CREATE TRIGGER payment_transactions_capture_account BEFORE INSERT ON payment_transactions
        FOR EACH ROW EXECUTE FUNCTION public.validate_payment_capture_account();

    CREATE TRIGGER payment_transactions_immutable BEFORE UPDATE OR DELETE OR TRUNCATE ON payment_transactions
        FOR EACH STATEMENT EXECUTE FUNCTION public.reject_payment_history_mutation();
    CREATE TRIGGER payment_status_history_immutable BEFORE UPDATE OR DELETE OR TRUNCATE ON payment_status_history
        FOR EACH STATEMENT EXECUTE FUNCTION public.reject_payment_history_mutation();
    CREATE TRIGGER refund_status_history_immutable BEFORE UPDATE OR DELETE OR TRUNCATE ON refund_status_history
        FOR EACH STATEMENT EXECUTE FUNCTION public.reject_payment_history_mutation();
    CREATE TRIGGER payment_receipts_immutable BEFORE UPDATE OR DELETE OR TRUNCATE ON payment_receipts
        FOR EACH STATEMENT EXECUTE FUNCTION public.reject_payment_history_mutation();
END
$migration$;

COMMIT;
