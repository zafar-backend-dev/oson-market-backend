-- Stage 3.13.10.2
-- Advertisement purchase attribution foundation.
-- Manual migration. Do not apply automatically.

BEGIN;

CREATE TABLE public.analytics_advertisement_clicks (
    click_event_id UUID PRIMARY KEY,

    subject_id UUID NOT NULL
        REFERENCES public.analytics_subjects(id)
        ON DELETE CASCADE,

    advertisement_id UUID NOT NULL,

    impression_id UUID NOT NULL,

    channel VARCHAR(8) NOT NULL
        CHECK (channel IN ('WEB', 'APP')),

    language VARCHAR(2) NOT NULL
        CHECK (language IN ('uz', 'ru')),

    placement VARCHAR(32) NOT NULL
        CHECK (placement IN (
            'HOME_BANNER',
            'BETWEEN_CATEGORIES',
            'BETWEEN_PRODUCTS',
            'PRODUCT_DETAIL',
            'HOME_POPUP',
            'SEARCH_RESULTS'
        )),

    clicked_at TIMESTAMPTZ NOT NULL,

    recorded_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_analytics_ad_click_owner
        UNIQUE (click_event_id, subject_id),

    CONSTRAINT uq_analytics_ad_click_impression
        UNIQUE (advertisement_id, impression_id),

    CONSTRAINT chk_analytics_ad_click_time
        CHECK (clicked_at <= recorded_at)
);

CREATE INDEX idx_analytics_ad_click_subject_time
    ON public.analytics_advertisement_clicks (
        subject_id,
        clicked_at DESC,
        click_event_id
    );

CREATE INDEX idx_analytics_ad_click_campaign_time
    ON public.analytics_advertisement_clicks (
        advertisement_id,
        clicked_at DESC
    );

CREATE TABLE public.analytics_advertisement_attributions (
    order_id UUID PRIMARY KEY,

    subject_id UUID NOT NULL
        REFERENCES public.analytics_subjects(id)
        ON DELETE CASCADE,

    click_event_id UUID NOT NULL,

    order_created_at TIMESTAMPTZ NOT NULL,

    attributed_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    attribution_model VARCHAR(32) NOT NULL
        DEFAULT 'LAST_VERIFIED_CLICK',

    attribution_window_seconds INTEGER NOT NULL
        DEFAULT 604800,

    CONSTRAINT fk_analytics_attribution_click_owner
        FOREIGN KEY (click_event_id, subject_id)
        REFERENCES public.analytics_advertisement_clicks (
            click_event_id,
            subject_id
        )
        ON DELETE CASCADE,

    CONSTRAINT chk_analytics_attribution_model
        CHECK (
            attribution_model = 'LAST_VERIFIED_CLICK'
        ),

    CONSTRAINT chk_analytics_attribution_window
        CHECK (
            attribution_window_seconds = 604800
        ),

    CONSTRAINT chk_analytics_attribution_time
        CHECK (
            order_created_at <= attributed_at
        )
);

CREATE INDEX idx_analytics_ad_attribution_subject
    ON public.analytics_advertisement_attributions (
        subject_id,
        order_created_at DESC
    );

CREATE INDEX idx_analytics_ad_attribution_click
    ON public.analytics_advertisement_attributions (
        click_event_id
    );

COMMIT;