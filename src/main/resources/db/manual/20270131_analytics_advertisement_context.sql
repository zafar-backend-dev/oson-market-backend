BEGIN;

ALTER TABLE public.analytics_events
    ADD COLUMN advertisement_id UUID,
    ADD COLUMN advertisement_placement VARCHAR(32);

ALTER TABLE public.analytics_events
    ADD CONSTRAINT chk_analytics_advertisement_context
    CHECK (
        (
            event_type IN (
                'ADVERTISEMENT_VIEWED',
                'ADVERTISEMENT_CLICKED',
                'ADVERTISEMENT_CLOSED',
                'ADVERTISEMENT_VIEW_DURATION',
                'ADVERTISEMENT_VIDEO_STARTED',
                'ADVERTISEMENT_VIDEO_COMPLETED'
            )
            AND advertisement_id IS NOT NULL
            AND advertisement_placement IS NOT NULL
            AND advertisement_placement IN (
                'HOME_BANNER',
                'BETWEEN_CATEGORIES',
                'BETWEEN_PRODUCTS',
                'PRODUCT_DETAIL',
                'HOME_POPUP',
                'SEARCH_RESULTS'
            )
        )
        OR
        (
            event_type NOT LIKE 'ADVERTISEMENT_%'
            AND advertisement_id IS NULL
            AND advertisement_placement IS NULL
        )
    );

CREATE INDEX idx_analytics_advertisement_events
    ON public.analytics_events (
        advertisement_id,
        occurred_at DESC
    )
    WHERE advertisement_id IS NOT NULL;

COMMIT;