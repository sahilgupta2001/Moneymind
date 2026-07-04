-- Recovery codes for two-factor auth: single-use fallbacks when the authenticator
-- device is lost. Stored only as BCrypt hashes (never plaintext); a row is marked
-- used once redeemed. Issued at enable time and on explicit regeneration.
CREATE TABLE IF NOT EXISTS user_backup_codes
(
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT       NOT NULL REFERENCES users (id),
    code_hash  VARCHAR(100) NOT NULL,
    used       BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_user_backup_codes_user ON user_backup_codes (user_id);
