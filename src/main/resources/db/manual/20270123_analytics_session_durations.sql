BEGIN;

ALTER TABLE public.analytics_sessions
    ADD COLUMN IF NOT EXISTS idle_duration_ms
        BIGINT NOT NULL DEFAULT 0
        CHECK (idle_duration_ms >= 0),

    ADD COLUMN IF NOT EXISTS background_duration_ms
        BIGINT NOT NULL DEFAULT 0
        CHECK (background_duration_ms >= 0),

    ADD COLUMN IF NOT EXISTS unknown_duration_ms
        BIGINT NOT NULL DEFAULT 0
        CHECK (unknown_duration_ms >= 0);

COMMIT;