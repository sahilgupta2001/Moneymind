-- Smart Import: staging area for payment messages (GPay/UPI) parsed into draft transactions,
-- plus a long-lived per-user API key the phone-forwarder webhook authenticates with.

CREATE TABLE IF NOT EXISTS pending_imports
(
    id                    BIGSERIAL PRIMARY KEY,
    user_id               BIGINT       NOT NULL,
    raw_text              VARCHAR(2000) NOT NULL,
    amount                NUMERIC(19, 4),
    currency              VARCHAR(3),
    direction             VARCHAR(10),                -- DEBIT | CREDIT
    merchant              VARCHAR(255),
    occurred_on           DATE,
    suggested_wallet_id   BIGINT,
    suggested_category_id BIGINT,
    status                VARCHAR(12)  NOT NULL DEFAULT 'PENDING', -- PENDING | CONFIRMED | REJECTED
    dedupe_key            VARCHAR(64)  NOT NULL,
    confidence            DOUBLE PRECISION NOT NULL DEFAULT 0,
    source                VARCHAR(20)  NOT NULL DEFAULT 'PASTE',    -- PASTE | WEBHOOK
    created_at            TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_pending_imports_user_status ON pending_imports (user_id, status);
-- Same message can't be staged twice for a user.
CREATE UNIQUE INDEX uq_pending_imports_user_dedupe ON pending_imports (user_id, dedupe_key);

-- Per-user webhook API key (null until generated).
ALTER TABLE users ADD COLUMN IF NOT EXISTS ingest_api_key VARCHAR(255);
CREATE UNIQUE INDEX IF NOT EXISTS idx_users_ingest_api_key ON users (ingest_api_key);
