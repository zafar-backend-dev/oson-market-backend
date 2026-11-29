BEGIN;
CREATE TABLE IF NOT EXISTS personal_user_blocks (
    id uuid PRIMARY KEY,
    blocker_id uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    blocked_id uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    UNIQUE (blocker_id, blocked_id),
    CHECK (blocker_id <> blocked_id)
);
CREATE INDEX IF NOT EXISTS personal_user_blocks_blocked_idx ON personal_user_blocks (blocked_id);
COMMIT;
