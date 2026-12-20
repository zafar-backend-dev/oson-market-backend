CREATE TABLE public.analytics_searches (
    id UUID PRIMARY KEY,

    session_id UUID NOT NULL
        REFERENCES public.analytics_sessions(id)
        ON DELETE CASCADE,

    catalog_keyword VARCHAR(120),

    language VARCHAR(2) NOT NULL
        CHECK (language IN ('uz', 'ru')),

    started_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    submitted_at TIMESTAMPTZ,

    completed_at TIMESTAMPTZ,

    result_count INTEGER
        CHECK (result_count >= 0),

    status VARCHAR(24) NOT NULL
        DEFAULT 'STARTED'
        CHECK (
            status IN (
                'STARTED',
                'SUBMITTED',
                'RESULTS',
                'NO_RESULTS',
                'CLEARED',
                'ABANDONED'
            )
        ),

    UNIQUE (id, session_id)
);

CREATE TABLE public.analytics_product_snapshots (
    id UUID PRIMARY KEY,

    session_id UUID NOT NULL
        REFERENCES public.analytics_sessions(id)
        ON DELETE CASCADE,

    product_id UUID NOT NULL,

    product_slug VARCHAR(200),

    product_title_uz VARCHAR(255),
    product_title_ru VARCHAR(255),

    brand_id UUID,
    brand_name VARCHAR(180),

    category_id UUID,
    category_name_uz VARCHAR(200),
    category_name_ru VARCHAR(200),

    variant_id UUID,
    variant_title_uz VARCHAR(150),
    variant_title_ru VARCHAR(150),

    image_id UUID,
    image_media_id UUID,
    image_position INTEGER
        CHECK (image_position >= 0),

    regular_price NUMERIC(19,2)
        CHECK (regular_price >= 0),

    sale_price NUMERIC(19,2)
        CHECK (sale_price >= 0),

    currency_code VARCHAR(8),

    captured_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    UNIQUE (id, session_id)
);

CREATE TABLE public.analytics_search_results (
    search_id UUID NOT NULL,

    session_id UUID NOT NULL,

    result_position INTEGER NOT NULL
        CHECK (result_position >= 1),

    product_id UUID NOT NULL,

    product_snapshot_id UUID,

    returned_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (search_id, result_position),

    FOREIGN KEY (search_id, session_id)
        REFERENCES public.analytics_searches(id, session_id)
        ON DELETE CASCADE,

    FOREIGN KEY (product_snapshot_id, session_id)
        REFERENCES public.analytics_product_snapshots(id, session_id)
        ON DELETE CASCADE
);

ALTER TABLE public.analytics_events
    ADD COLUMN product_snapshot_id UUID;

ALTER TABLE public.analytics_events
    ADD CONSTRAINT fk_analytics_event_product_snapshot
    FOREIGN KEY (product_snapshot_id, session_id)
    REFERENCES public.analytics_product_snapshots(id, session_id)
    ON DELETE CASCADE;

ALTER TABLE public.analytics_events
    ADD CONSTRAINT fk_analytics_event_search
    FOREIGN KEY (search_id, session_id)
    REFERENCES public.analytics_searches(id, session_id)
    ON DELETE CASCADE;

CREATE INDEX idx_analytics_searches_session
    ON public.analytics_searches(
        session_id,
        started_at DESC
    );

CREATE INDEX idx_analytics_searches_keyword
    ON public.analytics_searches(
        catalog_keyword,
        started_at DESC
    )
    WHERE catalog_keyword IS NOT NULL;

CREATE INDEX idx_analytics_search_results_product
    ON public.analytics_search_results(
        product_id,
        returned_at DESC
    );

CREATE INDEX idx_analytics_snapshots_product
    ON public.analytics_product_snapshots(
        product_id,
        captured_at DESC
    );

CREATE INDEX idx_analytics_snapshots_session
    ON public.analytics_product_snapshots(
        session_id,
        captured_at DESC
    );

CREATE INDEX idx_analytics_events_snapshot
    ON public.analytics_events(product_snapshot_id)
    WHERE product_snapshot_id IS NOT NULL;

CREATE INDEX idx_analytics_search_results_snapshot
    ON public.analytics_search_results(product_snapshot_id)
    WHERE product_snapshot_id IS NOT NULL;