BEGIN;

CREATE TABLE public.hamyon_payment_attempts (
    id uuid PRIMARY KEY,
    order_id uuid NOT NULL,
    idempotency_key uuid NOT NULL,
    shop_id varchar(100) NOT NULL,
    bank_card_id uuid NOT NULL REFERENCES public.payment_bank_cards(id),
    amount numeric(19,2) NOT NULL CHECK (amount > 0 AND amount <> 'NaN'),
    currency varchar(8) NOT NULL CHECK (currency = 'UZS'),
    provider varchar(30) NOT NULL CHECK (provider IN ('UZCARD', 'HUMO')),
    state varchar(10) NOT NULL DEFAULT 'CREATING' CHECK (state IN ('CREATING', 'UNKNOWN', 'OPEN', 'EXPIRED')),
    provider_payment_id varchar(128) UNIQUE,
    expires_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    FOREIGN KEY (order_id, currency) REFERENCES public.order_payment_terms(order_id, currency),
    UNIQUE (order_id, idempotency_key),
    CHECK ((state IN ('OPEN', 'EXPIRED') AND provider_payment_id IS NOT NULL AND expires_at IS NOT NULL)
        OR (state IN ('CREATING', 'UNKNOWN') AND provider_payment_id IS NULL AND expires_at IS NULL))
);

CREATE UNIQUE INDEX hamyon_payment_active_order ON public.hamyon_payment_attempts(order_id)
    WHERE state IN ('CREATING', 'UNKNOWN', 'OPEN');
CREATE UNIQUE INDEX hamyon_payment_active_amount ON public.hamyon_payment_attempts(shop_id, amount)
    WHERE state IN ('CREATING', 'UNKNOWN', 'OPEN');

COMMIT;
