ALTER TABLE wallet_users ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE wallet_users ADD COLUMN email_verification_code_hash VARCHAR(255);
ALTER TABLE wallet_users ADD COLUMN email_verification_expires_at TIMESTAMP WITH TIME ZONE;
