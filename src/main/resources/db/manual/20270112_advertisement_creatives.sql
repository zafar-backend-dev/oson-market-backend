BEGIN;

SET LOCAL lock_timeout = '5s';

DO $guard$
BEGIN
    IF current_database() <> 'osonmarket_local_test' THEN
        RAISE EXCEPTION 'Unexpected database';
    END IF;
END
$guard$;

ALTER TABLE advertisement_media
    ADD CONSTRAINT advertisement_media_owner_unique
    UNIQUE (advertisement_id, id);

CREATE TABLE advertisement_creatives (
    advertisement_id UUID NOT NULL
        REFERENCES advertisements(id),

    locale VARCHAR(16) NOT NULL,

    format VARCHAR(16) NOT NULL,

    media_id UUID,

    html_content TEXT,

    created_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (advertisement_id, locale),

    CONSTRAINT advertisement_creative_locale_check
        CHECK (locale IN ('UNIVERSAL', 'UZ', 'RU')),

    CONSTRAINT advertisement_creative_format_check
        CHECK (format IN ('IMAGE', 'VIDEO', 'HTML')),

    CONSTRAINT advertisement_creative_media_owner_fk
        FOREIGN KEY (advertisement_id, media_id)
        REFERENCES advertisement_media(advertisement_id, id),

    CONSTRAINT advertisement_creative_content_check
        CHECK (
            (
                format IN ('IMAGE', 'VIDEO')
                AND media_id IS NOT NULL
                AND html_content IS NULL
            )
            OR
            (
                format = 'HTML'
                AND media_id IS NULL
                AND html_content IS NOT NULL
                AND length(btrim(html_content)) > 0
                AND octet_length(html_content) <= 262144
            )
        )
);

CREATE INDEX advertisement_creative_media_idx
    ON advertisement_creatives(media_id)
    WHERE media_id IS NOT NULL;

COMMIT;