BEGIN;
INSERT INTO public.payment_methods(code, name_uz, name_ru, sort_order)
VALUES ('VISA','VISA','VISA',10), ('MASTERCARD','Mastercard','Mastercard',20),
       ('HUMO','HUMO','HUMO',30), ('UZCARD','UZCARD','UZCARD',40), ('CASH','Naqd pul','Наличные',50)
ON CONFLICT (code) DO NOTHING;
COMMIT;
