CREATE TABLE social_login_identities (
    id UUID PRIMARY KEY,
    provider VARCHAR(16) NOT NULL,
    provider_subject VARCHAR(255) NOT NULL,
    wallet_user_id UUID NOT NULL REFERENCES wallet_users(id),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_social_provider_subject UNIQUE (provider, provider_subject)
);
CREATE INDEX ix_social_identity_user ON social_login_identities(wallet_user_id);

CREATE TABLE social_login_codes (
    code_hash VARCHAR(64) PRIMARY KEY,
    wallet_user_id UUID NOT NULL REFERENCES wallet_users(id),
    expires_at TIMESTAMPTZ NOT NULL
);
