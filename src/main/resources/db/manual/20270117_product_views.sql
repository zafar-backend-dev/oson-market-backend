BEGIN;

CREATE TABLE IF NOT EXISTS public.product_view_visitors (
    product_id UUID NOT NULL
        REFERENCES public.products(id) ON DELETE CASCADE,

    visitor_key VARCHAR(80) NOT NULL,

    last_counted_at TIMESTAMPTZ NOT NULL,

    PRIMARY KEY (product_id, visitor_key)
);

CREATE TABLE IF NOT EXISTS public.product_view_totals (
    product_id UUID PRIMARY KEY
        REFERENCES public.products(id) ON DELETE CASCADE,

    view_count BIGINT NOT NULL DEFAULT 0,

    CHECK (view_count >= 0)
);

COMMIT;