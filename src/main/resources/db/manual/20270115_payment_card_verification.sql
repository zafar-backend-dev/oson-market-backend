CREATE TABLE payment_verification_credentials (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id)
        ON DELETE CASCADE,
    credential_type VARCHAR(32) NOT NULL
        CHECK (credential_type IN ('WEBAUTHN', 'ANDROID_KEY')),
    credential_id BYTEA NOT NULL UNIQUE,
    public_key BYTEA NOT NULL,
    signature_count BIGINT NOT NULL DEFAULT 0
        CHECK (signature_count >= 0),
    credential_version INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_used_at TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ
);

CREATE INDEX idx_payment_verification_credentials_user
    ON payment_verification_credentials(user_id)
    WHERE revoked_at IS NULL;

CREATE TABLE payment_verification_challenges (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id)
        ON DELETE CASCADE,
    session_id UUID NOT NULL REFERENCES refresh_tokens(id)
        ON DELETE CASCADE,
    order_id UUID,
    attempt_id UUID,
    purpose VARCHAR(32) NOT NULL
        CHECK (purpose IN ('REGISTER', 'COPY_CARD')),
    challenge BYTEA NOT NULL UNIQUE
        CHECK (octet_length(challenge) >= 32),
    credential_version INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ,
    CHECK (expires_at > created_at),
    CHECK (
        purpose <> 'COPY_CARD'
        OR (order_id IS NOT NULL AND attempt_id IS NOT NULL)
    )
);

CREATE INDEX idx_payment_verification_challenges_user
    ON payment_verification_challenges(user_id, session_id);

CREATE INDEX idx_payment_verification_challenges_expiry
    ON payment_verification_challenges(expires_at);