BEGIN;
ALTER TABLE personal_user_blocks ADD COLUMN IF NOT EXISTS created_at timestamptz;
ALTER TABLE personal_user_blocks ALTER COLUMN created_at SET DEFAULT CURRENT_TIMESTAMP;
COMMIT;
