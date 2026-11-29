BEGIN;
CREATE TABLE IF NOT EXISTS system_messages (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    recipient_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title_uz varchar(160) NOT NULL,
    title_ru varchar(160) NOT NULL,
    body_uz varchar(4000) NOT NULL,
    body_ru varchar(4000) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    read_at timestamptz
);
CREATE INDEX IF NOT EXISTS system_messages_recipient_idx ON system_messages(recipient_id, id DESC);
CREATE INDEX IF NOT EXISTS system_messages_unread_idx ON system_messages(recipient_id) WHERE read_at IS NULL;
ALTER TABLE product_comment_reports ADD COLUMN IF NOT EXISTS decision_reason_ru varchar(1000);
ALTER TABLE product_user_reports ADD COLUMN IF NOT EXISTS decision_reason_ru varchar(1000);
CREATE OR REPLACE VIEW moderation_reports AS
    SELECT id, 'COMMENT'::text AS kind, reporter_id, reported_user_id, comment_id,
           reason, details, created_at, status, decision_reason, decision_reason_ru
      FROM product_comment_reports
    UNION ALL
    SELECT id, 'USER'::text, reporter_id, reported_user_id, source_comment_id,
           reason, details, created_at, status, decision_reason, decision_reason_ru
      FROM product_user_reports;
COMMIT;
