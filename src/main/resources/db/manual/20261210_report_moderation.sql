BEGIN;
ALTER TABLE product_comment_reports
    ADD COLUMN IF NOT EXISTS status varchar(16) NOT NULL DEFAULT 'NEW'
        CHECK (status IN ('NEW', 'IN_REVIEW', 'RESOLVED', 'REJECTED')),
    ADD COLUMN IF NOT EXISTS decision_reason varchar(1000),
    ADD COLUMN IF NOT EXISTS decision_reason_ru varchar(1000);
ALTER TABLE product_user_reports
    ADD COLUMN IF NOT EXISTS status varchar(16) NOT NULL DEFAULT 'NEW'
        CHECK (status IN ('NEW', 'IN_REVIEW', 'RESOLVED', 'REJECTED')),
    ADD COLUMN IF NOT EXISTS decision_reason varchar(1000),
    ADD COLUMN IF NOT EXISTS decision_reason_ru varchar(1000);
CREATE INDEX IF NOT EXISTS product_comment_reports_moderation_idx ON product_comment_reports (status, created_at DESC);
CREATE INDEX IF NOT EXISTS product_user_reports_moderation_idx ON product_user_reports (status, created_at DESC);
CREATE OR REPLACE VIEW moderation_reports AS
    SELECT id, 'COMMENT'::text AS kind, reporter_id, reported_user_id, comment_id,
           reason, details, created_at, status, decision_reason, decision_reason_ru
      FROM product_comment_reports
    UNION ALL
    SELECT id, 'USER'::text, reporter_id, reported_user_id, source_comment_id,
           reason, details, created_at, status, decision_reason, decision_reason_ru
      FROM product_user_reports;
COMMIT;
