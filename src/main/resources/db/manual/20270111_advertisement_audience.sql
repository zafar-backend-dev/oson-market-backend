BEGIN;

ALTER TABLE advertisement_display_settings
    ADD COLUMN audience_mode VARCHAR(16)
        NOT NULL DEFAULT 'DISABLED',
    ADD COLUMN test_user_id UUID,
    ADD COLUMN audience_updated_at TIMESTAMPTZ
        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN audience_updated_by UUID;

ALTER TABLE advertisement_display_settings
    ADD CONSTRAINT advertisement_audience_mode_check
    CHECK (
        audience_mode IN (
            'DISABLED',
            'TEST_ONLY',
            'ALL_USERS'
        )
    );

ALTER TABLE advertisement_display_settings
    ADD CONSTRAINT advertisement_test_user_check
    CHECK (
        (audience_mode = 'TEST_ONLY'
            AND test_user_id IS NOT NULL)
        OR
        (audience_mode IN ('DISABLED', 'ALL_USERS')
            AND test_user_id IS NULL)
    );

CREATE INDEX advertisement_test_user_idx
    ON advertisement_display_settings(test_user_id)
    WHERE audience_mode = 'TEST_ONLY';

COMMIT;