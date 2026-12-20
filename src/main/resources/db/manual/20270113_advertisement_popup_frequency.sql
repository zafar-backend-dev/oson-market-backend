BEGIN;

DO $$
BEGIN
    IF current_database() <> 'osonmarket_local_test' THEN
        RAISE EXCEPTION 'Only local test database is allowed';
    END IF;
END $$;

ALTER TABLE advertisement_display_settings
    ADD COLUMN IF NOT EXISTS popup_frequency
        VARCHAR(16) NOT NULL DEFAULT 'SESSION',
    ADD COLUMN IF NOT EXISTS popup_interval_minutes
        INTEGER NOT NULL DEFAULT 60;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'ck_ad_popup_frequency'
          AND conrelid =
              'advertisement_display_settings'::regclass
    ) THEN
        ALTER TABLE advertisement_display_settings
            ADD CONSTRAINT ck_ad_popup_frequency
            CHECK (
                popup_frequency IN (
                    'SESSION',
                    'DAILY',
                    'APP_LAUNCH',
                    'INTERVAL'
                )
            );
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'ck_ad_popup_interval'
          AND conrelid =
              'advertisement_display_settings'::regclass
    ) THEN
        ALTER TABLE advertisement_display_settings
            ADD CONSTRAINT ck_ad_popup_interval
            CHECK (
                popup_interval_minutes BETWEEN 1 AND 1440
            );
    END IF;
END $$;

COMMIT;