BEGIN;

CREATE OR REPLACE FUNCTION public.guard_reviewer_financial_transaction()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM public.payments p
        JOIN public.orders o ON o.id = p.order_id
        WHERE p.id = NEW.payment_id
        AND (
            o.reviewer_test_order IS TRUE
            OR p.payment_method_code = 'TEST'
        )
    ) THEN
        RAISE EXCEPTION
            'Reviewer payments cannot enter the real financial ledger';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER reviewer_transaction_guard
BEFORE INSERT OR UPDATE
ON public.payment_transactions
FOR EACH ROW
EXECUTE FUNCTION public.guard_reviewer_financial_transaction();

CREATE TRIGGER reviewer_refund_guard
BEFORE INSERT OR UPDATE
ON public.refunds
FOR EACH ROW
EXECUTE FUNCTION public.guard_reviewer_financial_transaction();

ROLLBACK;
