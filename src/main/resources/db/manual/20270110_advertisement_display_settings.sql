BEGIN;

CREATE TABLE IF NOT EXISTS advertisement_display_settings (
    advertisement_id UUID PRIMARY KEY
        REFERENCES advertisements(id) ON DELETE RESTRICT,

    home_banner BOOLEAN NOT NULL DEFAULT FALSE,
    between_categories BOOLEAN NOT NULL DEFAULT FALSE,
    between_products BOOLEAN NOT NULL DEFAULT FALSE,
    product_detail BOOLEAN NOT NULL DEFAULT FALSE,
    home_popup BOOLEAN NOT NULL DEFAULT FALSE,
    search_results BOOLEAN NOT NULL DEFAULT FALSE,

    close_delay_seconds INTEGER NOT NULL DEFAULT 0
        CHECK (close_delay_seconds BETWEEN 0 AND 60),

    content_mode VARCHAR(16) NOT NULL DEFAULT 'UNIVERSAL'
        CHECK (content_mode IN ('UNIVERSAL', 'LOCALIZED')),

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

COMMIT;