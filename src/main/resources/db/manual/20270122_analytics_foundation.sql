CREATE TABLE public.analytics_subjects (
    id UUID PRIMARY KEY,
    user_id UUID UNIQUE
        REFERENCES public.users(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE public.analytics_consents (
    subject_id UUID PRIMARY KEY
        REFERENCES public.analytics_subjects(id) ON DELETE CASCADE,
    analytics_allowed BOOLEAN NOT NULL DEFAULT FALSE,
    personalization_allowed BOOLEAN NOT NULL DEFAULT FALSE,
    policy_version INTEGER NOT NULL DEFAULT 1,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (
        NOT personalization_allowed OR analytics_allowed
    )
);

CREATE TABLE public.analytics_sessions (
    id UUID PRIMARY KEY,
    subject_id UUID NOT NULL
        REFERENCES public.analytics_subjects(id) ON DELETE CASCADE,
    channel VARCHAR(8) NOT NULL
        CHECK (channel IN ('WEB', 'APP', 'IOS')),
    language VARCHAR(2) NOT NULL
        CHECK (language IN ('uz', 'ru')),
    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_activity_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_at TIMESTAMPTZ,
    active_duration_ms BIGINT NOT NULL DEFAULT 0
        CHECK (active_duration_ms >= 0)
);

CREATE TABLE public.analytics_event_types (
    code VARCHAR(64) PRIMARY KEY,
    category VARCHAR(32) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE public.analytics_events (
    event_id UUID PRIMARY KEY,
    session_id UUID NOT NULL
        REFERENCES public.analytics_sessions(id) ON DELETE CASCADE,
    sequence_no BIGINT NOT NULL
        CHECK (sequence_no >= 0),
    event_type VARCHAR(64) NOT NULL
        REFERENCES public.analytics_event_types(code),
    occurred_at TIMESTAMPTZ NOT NULL,
    received_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    screen_code VARCHAR(64),
    element_code VARCHAR(96),
    product_id UUID,
    category_id UUID,
    variant_id UUID,
    image_id UUID,
    search_id UUID,
    catalog_keyword VARCHAR(120),
    result_count INTEGER CHECK (result_count >= 0),
    result_position INTEGER CHECK (result_position >= 0),
    duration_ms BIGINT CHECK (duration_ms >= 0),
    image_position INTEGER CHECK (image_position >= 0),
    zoom_level NUMERIC(6,2) CHECK (zoom_level >= 1),
    scroll_percent SMALLINT
        CHECK (scroll_percent BETWEEN 0 AND 100),
    quantity INTEGER CHECK (quantity >= 0),
    UNIQUE (session_id, sequence_no)
);

CREATE TABLE public.analytics_admin_access (
    id UUID PRIMARY KEY,
    admin_user_id UUID
        REFERENCES public.users(id) ON DELETE SET NULL,
    subject_id UUID
        REFERENCES public.analytics_subjects(id) ON DELETE CASCADE,
    action_code VARCHAR(64) NOT NULL,
    accessed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_analytics_sessions_subject
    ON public.analytics_sessions(subject_id, started_at DESC);

CREATE INDEX idx_analytics_events_session
    ON public.analytics_events(session_id, occurred_at DESC);

CREATE INDEX idx_analytics_events_type
    ON public.analytics_events(event_type, occurred_at DESC);

CREATE INDEX idx_analytics_events_product
    ON public.analytics_events(product_id, occurred_at DESC)
    WHERE product_id IS NOT NULL;

CREATE INDEX idx_analytics_events_image
    ON public.analytics_events(image_id, occurred_at DESC)
    WHERE image_id IS NOT NULL;

CREATE INDEX idx_analytics_events_category
    ON public.analytics_events(category_id, occurred_at DESC)
    WHERE category_id IS NOT NULL;

CREATE INDEX idx_analytics_events_search
    ON public.analytics_events(search_id, occurred_at DESC)
    WHERE search_id IS NOT NULL;

CREATE INDEX idx_analytics_events_retention
    ON public.analytics_events(received_at);

CREATE INDEX idx_analytics_admin_access
    ON public.analytics_admin_access(admin_user_id, accessed_at DESC);

INSERT INTO public.analytics_event_types (code, category)
VALUES
('SESSION_STARTED', 'SESSION'),
('SESSION_ENDED', 'SESSION'),
('APP_OPENED', 'SESSION'),
('APP_BACKGROUNDED', 'SESSION'),
('APP_RESUMED', 'SESSION'),
('NETWORK_OFFLINE', 'SESSION'),
('NETWORK_ONLINE', 'SESSION'),
('PAGE_ENTERED', 'NAVIGATION'),
('PAGE_EXITED', 'NAVIGATION'),
('PAGE_REFRESHED', 'NAVIGATION'),
('PULL_TO_REFRESH', 'NAVIGATION'),
('NAVIGATION_BACK', 'NAVIGATION'),
('NAVIGATION_FORWARD', 'NAVIGATION'),
('BUTTON_CLICKED', 'INTERFACE'),
('LINK_CLICKED', 'INTERFACE'),
('ICON_CLICKED', 'INTERFACE'),
('MENU_OPENED', 'INTERFACE'),
('MENU_CLOSED', 'INTERFACE'),
('MODAL_OPENED', 'INTERFACE'),
('MODAL_CLOSED', 'INTERFACE'),
('OPTION_SELECTED', 'INTERFACE'),
('SCROLL_DEPTH', 'INTERFACE'),
('ELEMENT_VISIBLE', 'INTERFACE'),
('ELEMENT_VIEW_DURATION', 'INTERFACE'),
('INPUT_FOCUSED', 'INPUT'),
('INPUT_STARTED', 'INPUT'),
('INPUT_CHANGED', 'INPUT'),
('INPUT_CLEARED', 'INPUT'),
('INPUT_BLURRED', 'INPUT'),
('INPUT_ABANDONED', 'INPUT'),
('INPUT_SUBMITTED', 'INPUT'),
('SEARCH_STARTED', 'SEARCH'),
('SEARCH_SUBMITTED', 'SEARCH'),
('SEARCH_RESULTS', 'SEARCH'),
('SEARCH_NO_RESULTS', 'SEARCH'),
('SEARCH_RESULT_CLICKED', 'SEARCH'),
('SEARCH_CLEARED', 'SEARCH'),
('SEARCH_ABANDONED', 'SEARCH'),
('SEARCH_REPEATED', 'SEARCH'),
('CATEGORY_OPENED', 'CATALOG'),
('CATEGORY_VIEW_DURATION', 'CATALOG'),
('FILTER_APPLIED', 'CATALOG'),
('FILTER_CLEARED', 'CATALOG'),
('SORT_CHANGED', 'CATALOG'),
('PRODUCT_IMPRESSION', 'PRODUCT'),
('PRODUCT_OPENED', 'PRODUCT'),
('PRODUCT_CLOSED', 'PRODUCT'),
('PRODUCT_VIEW_DURATION', 'PRODUCT'),
('PRODUCT_SHARED', 'PRODUCT'),
('PRODUCT_VARIANT_SELECTED', 'PRODUCT'),
('PRODUCT_DESCRIPTION_VIEWED', 'PRODUCT'),
('PRODUCT_PRICE_VIEWED', 'PRODUCT'),
('PRODUCT_REVIEW_VIEWED', 'PRODUCT'),
('PRODUCT_IMAGE_VISIBLE', 'IMAGE'),
('PRODUCT_IMAGE_OPENED', 'IMAGE'),
('PRODUCT_IMAGE_CLOSED', 'IMAGE'),
('PRODUCT_IMAGE_CHANGED', 'IMAGE'),
('PRODUCT_IMAGE_VIEW_DURATION', 'IMAGE'),
('PRODUCT_IMAGE_ZOOM_IN', 'IMAGE'),
('PRODUCT_IMAGE_ZOOM_OUT', 'IMAGE'),
('PRODUCT_IMAGE_SWIPED', 'IMAGE'),
('PRODUCT_IMAGE_FULLSCREEN', 'IMAGE'),
('FAVORITE_ADDED', 'FAVORITES'),
('FAVORITE_REMOVED', 'FAVORITES'),
('FAVORITES_OPENED', 'FAVORITES'),
('CART_OPENED', 'CART'),
('CART_CLOSED', 'CART'),
('CART_ITEM_ADDED', 'CART'),
('CART_ITEM_REMOVED', 'CART'),
('CART_QUANTITY_CHANGED', 'CART'),
('CART_ABANDONED', 'CART'),
('CHECKOUT_STARTED', 'CHECKOUT'),
('CHECKOUT_ABANDONED', 'CHECKOUT'),
('DELIVERY_METHOD_SELECTED', 'CHECKOUT'),
('ORDER_CREATED', 'ORDER'),
('ORDER_CANCELLED', 'ORDER'),
('ORDER_VIEWED', 'ORDER'),
('ORDER_COMPLETED', 'ORDER'),
('PAYMENT_METHOD_SELECTED', 'PAYMENT'),
('PAYMENT_STARTED', 'PAYMENT'),
('PAYMENT_SUCCEEDED', 'PAYMENT'),
('PAYMENT_FAILED', 'PAYMENT'),
('PAYMENT_CANCELLED', 'PAYMENT'),
('CHAT_OPENED', 'CHAT'),
('CHAT_CLOSED', 'CHAT'),
('CHAT_TYPING_STARTED', 'CHAT'),
('CHAT_TYPING_STOPPED', 'CHAT'),
('CHAT_DRAFT_CLEARED', 'CHAT'),
('CHAT_DRAFT_ABANDONED', 'CHAT'),
('CHAT_MESSAGE_SENT', 'CHAT'),
('CHAT_MESSAGE_DELETED', 'CHAT'),
('CHAT_VOICE_SENT', 'CHAT'),
('CHAT_ATTACHMENT_SENT', 'CHAT'),
('CHAT_REACTION_ADDED', 'CHAT'),
('ADVERTISEMENT_VIEWED', 'ADVERTISEMENT'),
('ADVERTISEMENT_CLICKED', 'ADVERTISEMENT'),
('ADVERTISEMENT_CLOSED', 'ADVERTISEMENT'),
('ADVERTISEMENT_VIEW_DURATION', 'ADVERTISEMENT'),
('ADVERTISEMENT_VIDEO_STARTED', 'ADVERTISEMENT'),
('ADVERTISEMENT_VIDEO_COMPLETED', 'ADVERTISEMENT'),
('NOTIFICATION_OPENED', 'NOTIFICATION'),
('NOTIFICATION_CLICKED', 'NOTIFICATION'),
('PROFILE_OPENED', 'PROFILE'),
('PROFILE_UPDATED', 'PROFILE'),
('AVATAR_CHANGED', 'PROFILE'),
('LANGUAGE_CHANGED', 'SETTINGS'),
('SETTINGS_OPENED', 'SETTINGS'),
('LOGIN_SUCCEEDED', 'AUTH'),
('LOGOUT', 'AUTH'),
('API_ERROR', 'SYSTEM'),
('UI_ERROR', 'SYSTEM'),
('PAGE_LOAD_DURATION', 'SYSTEM');