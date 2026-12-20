BEGIN;

CREATE TABLE IF NOT EXISTS public.favorites (
    user_id UUID NOT NULL
        REFERENCES public.users(id) ON DELETE CASCADE,
    product_id UUID NOT NULL
        REFERENCES public.products(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, product_id)
);

CREATE INDEX IF NOT EXISTS idx_favorites_product_id
    ON public.favorites(product_id);

COMMIT;
