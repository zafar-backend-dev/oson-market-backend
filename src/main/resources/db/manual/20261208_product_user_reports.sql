BEGIN;

CREATE TABLE IF NOT EXISTS product_user_reports (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reporter_id uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    reported_user_id uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    source_comment_id uuid REFERENCES product_comments (id) ON DELETE SET NULL,
    reason varchar(32) NOT NULL CHECK (reason IN (
        'SPAM', 'INSULT', 'INAPPROPRIATE', 'MISINFORMATION', 'PERSONAL_DATA', 'OTHER'
    )),
    details varchar(500),
    created_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT product_user_reports_unique UNIQUE (reporter_id, reported_user_id),
    CONSTRAINT product_user_reports_other_author CHECK (reporter_id <> reported_user_id)
);

CREATE INDEX IF NOT EXISTS product_user_reports_reporter_time_idx
    ON product_user_reports (reporter_id, created_at);
CREATE INDEX IF NOT EXISTS product_user_reports_reported_user_idx ON product_user_reports (reported_user_id);
CREATE INDEX IF NOT EXISTS product_user_reports_source_comment_idx ON product_user_reports (source_comment_id);

COMMIT;
