CREATE TABLE IF NOT EXISTS wallets
(
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT         NOT NULL REFERENCES users (id),
    name          VARCHAR(100)   NOT NULL,
    type          VARCHAR(50)    NOT NULL,
    currency      VARCHAR(3)     NOT NULL DEFAULT 'USD',
    balance       NUMERIC(19, 4) NOT NULL DEFAULT 0,
    color         VARCHAR(20),
    icon          VARCHAR(50),
    archived      BOOLEAN        NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMP      NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_wallets_user_id ON wallets (user_id);
