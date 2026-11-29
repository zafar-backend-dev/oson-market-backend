BEGIN;

CREATE TABLE IF NOT EXISTS product_comment_reports (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reporter_id uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    comment_id uuid NOT NULL REFERENCES product_comments (id) ON DELETE CASCADE,
    reported_user_id uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    reason varchar(32) NOT NULL CHECK (reason IN (
        'SPAM', 'INSULT', 'INAPPROPRIATE', 'MISINFORMATION', 'PERSONAL_DATA', 'OTHER'
    )),
    details varchar(500),
    created_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT product_comment_reports_unique UNIQUE (reporter_id, comment_id),
    CONSTRAINT product_comment_reports_other_author CHECK (reporter_id <> reported_user_id)
);

CREATE INDEX IF NOT EXISTS product_comment_reports_reporter_time_idx
    ON product_comment_reports (reporter_id, created_at);
CREATE INDEX IF NOT EXISTS product_comment_reports_comment_idx ON product_comment_reports (comment_id);
CREATE INDEX IF NOT EXISTS product_comment_reports_reported_user_idx ON product_comment_reports (reported_user_id);

COMMIT;
