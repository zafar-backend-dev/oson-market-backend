BEGIN;

SET LOCAL lock_timeout = '5s';
SET LOCAL statement_timeout = '30s';

DO $guard$
BEGIN
    IF current_database() <> 'osonmarket_local_test' THEN
        RAISE EXCEPTION 'Only local test database is allowed';
    END IF;
END
$guard$;

CREATE TABLE advertisement_packages (
    advertisement_id UUID NOT NULL
        REFERENCES advertisement_display_settings(
            advertisement_id
        ) ON DELETE RESTRICT,

    locale VARCHAR(16) NOT NULL,

    original_filename VARCHAR(255) NOT NULL,

    archive_content BYTEA NOT NULL,

    archive_size_bytes BIGINT NOT NULL,

    expanded_size_bytes BIGINT NOT NULL,

    file_count INTEGER NOT NULL,

    sha256 VARCHAR(64) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (advertisement_id, locale),

    CONSTRAINT advertisement_package_locale_check
        CHECK (
            locale IN ('UNIVERSAL', 'UZ', 'RU')
        ),

    CONSTRAINT advertisement_package_filename_check
        CHECK (
            length(btrim(original_filename)) > 0
        ),

    CONSTRAINT advertisement_package_archive_check
        CHECK (
            archive_size_bytes BETWEEN 1 AND 31457280
            AND archive_size_bytes =
                octet_length(archive_content)
        ),

    CONSTRAINT advertisement_package_expanded_check
        CHECK (
            expanded_size_bytes BETWEEN 1 AND 52428800
        ),

    CONSTRAINT advertisement_package_count_check
        CHECK (
            file_count BETWEEN 1 AND 100
        ),

    CONSTRAINT advertisement_package_hash_check
        CHECK (
            sha256 ~ '^[0-9a-f]{64}$'
        ),

    CONSTRAINT advertisement_package_dates_check
        CHECK (
            updated_at >= created_at
        )
);

COMMIT;