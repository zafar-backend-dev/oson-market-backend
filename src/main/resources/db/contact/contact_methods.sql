CREATE TABLE IF NOT EXISTS public.contact_methods (
    id UUID PRIMARY KEY,
    type VARCHAR(30) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    title_uz VARCHAR(150) NOT NULL,
    title_ru VARCHAR(150) NOT NULL,
    contact_value VARCHAR(2048) NOT NULL,
    sort_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT contact_sort_order_check
        CHECK (sort_order >= 0)
);

CREATE INDEX IF NOT EXISTS idx_contact_methods_display
    ON public.contact_methods (
        enabled,
        sort_order,
        created_at
    );