BEGIN;

CREATE TABLE IF NOT EXISTS public.advertisement_statistics_events (
    event_id UUID PRIMARY KEY,
    advertisement_id UUID NOT NULL
        REFERENCES public.advertisements(id) ON DELETE CASCADE,
    impression_id UUID NOT NULL,
    event_type VARCHAR(16) NOT NULL
        CHECK (event_type IN ('IMPRESSION', 'CLICK')),
    visitor_key VARCHAR(80) NOT NULL,
    channel VARCHAR(8) NOT NULL
        CHECK (channel IN ('WEB', 'APP')),
    language VARCHAR(2) NOT NULL
        CHECK (language IN ('uz', 'ru')),
    placement VARCHAR(32) NOT NULL,
    audience_mode VARCHAR(16) NOT NULL
        CHECK (audience_mode IN ('ALL_USERS', 'TEST_ONLY')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    UNIQUE (advertisement_id, impression_id, event_type)
);

CREATE INDEX IF NOT EXISTS idx_ad_statistics_ad_date
    ON public.advertisement_statistics_events
    (advertisement_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_ad_statistics_visitor
    ON public.advertisement_statistics_events
    (advertisement_id, visitor_key, event_type);

COMMIT;