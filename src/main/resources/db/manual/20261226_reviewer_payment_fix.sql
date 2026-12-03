BEGIN;

ALTER TABLE public.payments
DROP CONSTRAINT payments_check1;

ALTER TABLE public.payments
ADD CONSTRAINT payments_check1
CHECK (
    (payment_method_code IN ('CASH', 'TEST'))
    = (bank_card_id IS NULL)
);

ALTER TABLE public.payments
ADD CONSTRAINT payments_test_status_check
CHECK (
    payment_method_code <> 'TEST'
    OR status IN ('DRAFT', 'CANCELLED')
);

ROLLBACK;
