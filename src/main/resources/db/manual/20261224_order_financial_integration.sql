BEGIN;
CREATE OR REPLACE VIEW public.payment_ledger_entries AS
WITH RECURSIVE ledger AS (
    SELECT p.order_id, t.id, t.payment_id, t.recorded_at, t.amount, t.kind AS family, 1 AS direction
    FROM public.payment_transactions t JOIN public.payments p ON p.id = t.payment_id
    LEFT JOIN public.refunds r ON r.id = t.refund_id
    WHERE p.status = 'APPROVED' AND (t.kind = 'PAYMENT_CAPTURE'
        OR (t.kind = 'REFUND_PAYOUT' AND r.status = 'CONFIRMED'))
    UNION ALL
    SELECT l.order_id, t.id, t.payment_id, t.recorded_at, t.amount, l.family, -l.direction
    FROM ledger l JOIN public.payment_transactions t ON t.related_transaction_id = l.id
    WHERE t.kind = 'REVERSAL'
)
SELECT order_id, id, payment_id, recorded_at,
       CASE WHEN family = 'PAYMENT_CAPTURE' THEN amount * direction ELSE 0 END AS gross,
       CASE WHEN family = 'REFUND_PAYOUT' THEN amount * direction ELSE 0 END AS refunded
FROM ledger;

CREATE OR REPLACE VIEW public.order_ledger_totals AS
SELECT order_id, SUM(gross) AS captured, SUM(refunded) AS refunded
FROM public.payment_ledger_entries GROUP BY order_id;

CREATE OR REPLACE FUNCTION public.guard_payment_capture_limit() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog, public AS $body$
DECLARE
    net_paid numeric;
    maximum numeric;
    request_amount numeric;
    order_key uuid;
BEGIN
    IF NEW.kind <> 'PAYMENT_CAPTURE' THEN RETURN NEW; END IF;
    SELECT p.order_id, p.requested_amount INTO order_key, request_amount
    FROM public.payments p WHERE p.id = NEW.payment_id;
    UPDATE public.orders o SET grand_total = o.grand_total WHERE o.id = order_key
        RETURNING o.grand_total INTO maximum;
    SELECT COALESCE((SELECT captured - refunded FROM public.order_ledger_totals WHERE order_id = order_key), 0)
    INTO net_paid;
    -- Count captures already inserted in this transaction even when their approval has not been flushed yet.
    SELECT net_paid + COALESCE(SUM(t.amount), 0) INTO net_paid
    FROM public.payment_transactions t JOIN public.payments p ON p.id = t.payment_id
    WHERE p.order_id = order_key AND t.kind = 'PAYMENT_CAPTURE' AND p.status <> 'APPROVED';
    IF maximum IS NULL OR NEW.amount > request_amount OR GREATEST(net_paid, 0) + NEW.amount > maximum THEN
        RAISE EXCEPTION 'Capture exceeds allowed amount' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END
$body$;

CREATE OR REPLACE FUNCTION public.guard_order_payment_total() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog, public AS $body$
BEGIN
    IF (OLD.grand_total, OLD.currency_code, OLD.subtotal, OLD.discount_total, OLD.shipping_total,
        OLD.fulfillment_method, OLD.delivery_distance_km, OLD.delivery_price_per_km)
       IS DISTINCT FROM
       (NEW.grand_total, NEW.currency_code, NEW.subtotal, NEW.discount_total, NEW.shipping_total,
        NEW.fulfillment_method, NEW.delivery_distance_km, NEW.delivery_price_per_km)
       AND EXISTS (SELECT 1 FROM public.order_payment_terms WHERE order_id = OLD.id) THEN
        RAISE EXCEPTION 'Order payment terms are locked' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END
$body$;
DROP TRIGGER IF EXISTS orders_payment_total_locked ON public.orders;
CREATE TRIGGER orders_payment_total_locked BEFORE UPDATE OF grand_total, currency_code, subtotal, discount_total,
    shipping_total, fulfillment_method, delivery_distance_km, delivery_price_per_km
ON public.orders FOR EACH ROW EXECUTE FUNCTION public.guard_order_payment_total();
COMMIT;
