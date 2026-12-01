BEGIN;

-- Refuse to bless inconsistent legacy data. Existing financial records are never repaired here.
DO $check$
BEGIN
    IF EXISTS (
        SELECT 1 FROM public.payments p WHERE p.status = 'APPROVED' AND NOT EXISTS (
            SELECT 1 FROM public.payment_transactions t WHERE t.payment_id = p.id AND t.kind = 'PAYMENT_CAPTURE'
        )
    ) THEN
        RAISE EXCEPTION 'Existing approved payment without capture' USING ERRCODE = '23514';
    END IF;
END
$check$;

CREATE OR REPLACE FUNCTION public.require_approved_payment_capture() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog, public AS $body$
BEGIN
    IF EXISTS (SELECT 1 FROM public.payments p WHERE p.id = NEW.id AND p.status = 'APPROVED')
        AND NOT EXISTS (SELECT 1 FROM public.payment_transactions t
                        WHERE t.payment_id = NEW.id AND t.kind = 'PAYMENT_CAPTURE') THEN
        RAISE EXCEPTION 'Approved payment requires a capture' USING ERRCODE = '23514';
    END IF;
    RETURN NULL;
END
$body$;

DROP TRIGGER IF EXISTS payments_approved_requires_capture ON public.payments;
CREATE CONSTRAINT TRIGGER payments_approved_requires_capture
AFTER INSERT OR UPDATE ON public.payments DEFERRABLE INITIALLY DEFERRED
FOR EACH ROW EXECUTE FUNCTION public.require_approved_payment_capture();

CREATE OR REPLACE FUNCTION public.guard_payment_capture_limit() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog, public AS $body$
DECLARE
    captured numeric;
    maximum numeric;
    request_amount numeric;
    order_key uuid;
BEGIN
    IF NEW.kind <> 'PAYMENT_CAPTURE' THEN RETURN NEW; END IF;
    SELECT p.order_id, p.requested_amount INTO order_key, request_amount
    FROM public.payments p WHERE p.id = NEW.payment_id;

    -- Share the order lock with submit, approve, fulfillment changes and account deletion.
    -- Bump the row version so repeatable-read writers cannot use a stale capture snapshot.
    UPDATE public.orders o SET grand_total = o.grand_total WHERE o.id = order_key
        RETURNING o.grand_total INTO maximum;
    SELECT COALESCE(SUM(t.amount), 0) INTO captured
    FROM public.payment_transactions t JOIN public.payments p ON p.id = t.payment_id
    WHERE p.order_id = order_key AND t.kind = 'PAYMENT_CAPTURE';
    IF maximum IS NULL OR NEW.amount > request_amount OR captured + NEW.amount > maximum THEN
        RAISE EXCEPTION 'Capture exceeds allowed amount' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END
$body$;

DROP TRIGGER IF EXISTS payment_transactions_capture_limit ON public.payment_transactions;
CREATE TRIGGER payment_transactions_capture_limit BEFORE INSERT ON public.payment_transactions
FOR EACH ROW EXECUTE FUNCTION public.guard_payment_capture_limit();

CREATE OR REPLACE FUNCTION public.guard_captured_payment_identity() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog, public AS $body$
BEGIN
    IF NEW IS DISTINCT FROM OLD AND (
        OLD.status = 'APPROVED'
        OR EXISTS (SELECT 1 FROM public.payment_transactions t
                   WHERE t.payment_id = OLD.id AND t.kind = 'PAYMENT_CAPTURE')
    ) AND (OLD.status = 'APPROVED'
        OR (OLD.order_id, OLD.currency, OLD.requested_amount, OLD.destination_account_id, OLD.bank_card_id)
            IS DISTINCT FROM (NEW.order_id, NEW.currency, NEW.requested_amount, NEW.destination_account_id, NEW.bank_card_id)) THEN
        RAISE EXCEPTION 'Captured payment data is immutable' USING ERRCODE = '55000';
    END IF;
    RETURN NEW;
END
$body$;

DROP TRIGGER IF EXISTS payments_captured_identity_locked ON public.payments;
CREATE TRIGGER payments_captured_identity_locked BEFORE UPDATE ON public.payments
FOR EACH ROW EXECUTE FUNCTION public.guard_captured_payment_identity();

CREATE OR REPLACE FUNCTION public.guard_order_payment_total() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog, public AS $body$
BEGIN
    IF (OLD.grand_total, OLD.currency_code, OLD.subtotal, OLD.discount_total, OLD.shipping_total)
          IS DISTINCT FROM (NEW.grand_total, NEW.currency_code, NEW.subtotal, NEW.discount_total, NEW.shipping_total)
       AND EXISTS (SELECT 1 FROM public.order_payment_terms WHERE order_id = OLD.id) THEN
        RAISE EXCEPTION 'Order payment terms are locked' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END
$body$;

DROP TRIGGER IF EXISTS orders_payment_total_locked ON public.orders;
CREATE TRIGGER orders_payment_total_locked BEFORE UPDATE OF grand_total, currency_code, subtotal, discount_total, shipping_total
ON public.orders FOR EACH ROW EXECUTE FUNCTION public.guard_order_payment_total();

CREATE OR REPLACE FUNCTION public.check_order_payment_terms() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog, public AS $body$
DECLARE
    order_total numeric;
    order_currency varchar(8);
BEGIN
    SELECT grand_total, currency_code INTO order_total, order_currency
    FROM public.orders WHERE id = NEW.order_id FOR UPDATE;
    IF (order_total, order_currency) IS DISTINCT FROM (NEW.amount_due, NEW.currency) THEN
        RAISE EXCEPTION 'Payment terms must match the order' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END
$body$;

DROP TRIGGER IF EXISTS order_payment_terms_check ON public.order_payment_terms;
CREATE TRIGGER order_payment_terms_check BEFORE INSERT ON public.order_payment_terms
FOR EACH ROW EXECUTE FUNCTION public.check_order_payment_terms();

DROP TRIGGER IF EXISTS order_payment_terms_immutable ON public.order_payment_terms;
CREATE TRIGGER order_payment_terms_immutable BEFORE UPDATE OR DELETE OR TRUNCATE ON public.order_payment_terms
FOR EACH STATEMENT EXECUTE FUNCTION public.reject_payment_history_mutation();

-- Erasure may clear only the customer actor identifier. Financial and admin audit fields remain immutable.
CREATE OR REPLACE FUNCTION public.guard_payment_history_anonymization() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog, public AS $body$
BEGIN
    IF OLD.actor_role = 'USER' AND OLD.actor_user_id IS NOT NULL AND NEW.actor_user_id IS NULL
        AND (to_jsonb(NEW) - 'actor_user_id') = (to_jsonb(OLD) - 'actor_user_id') THEN
        RETURN NEW;
    END IF;
    RAISE EXCEPTION 'Payment history is immutable' USING ERRCODE = '55000';
END
$body$;

DROP TRIGGER IF EXISTS payment_status_history_immutable ON public.payment_status_history;
CREATE TRIGGER payment_status_history_immutable BEFORE DELETE OR TRUNCATE ON public.payment_status_history
FOR EACH STATEMENT EXECUTE FUNCTION public.reject_payment_history_mutation();

DROP TRIGGER IF EXISTS payment_status_history_anonymize ON public.payment_status_history;
CREATE TRIGGER payment_status_history_anonymize BEFORE UPDATE ON public.payment_status_history
FOR EACH ROW EXECUTE FUNCTION public.guard_payment_history_anonymization();

CREATE TABLE IF NOT EXISTS public.payment_crypto_key_checks (
    purpose varchar(30) PRIMARY KEY,
    verifier bytea NOT NULL CHECK (octet_length(verifier) = 32)
);

DROP TRIGGER IF EXISTS payment_crypto_key_checks_immutable ON public.payment_crypto_key_checks;
CREATE TRIGGER payment_crypto_key_checks_immutable BEFORE UPDATE OR DELETE OR TRUNCATE ON public.payment_crypto_key_checks
FOR EACH STATEMENT EXECUTE FUNCTION public.reject_payment_history_mutation();

COMMIT;
