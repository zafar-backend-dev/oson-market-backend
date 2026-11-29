BEGIN;
CREATE TABLE IF NOT EXISTS legal_terms_acceptances (
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    revision_id uuid NOT NULL REFERENCES legal_document_revisions(id) ON DELETE CASCADE,
    accepted_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, revision_id)
);
COMMIT;
