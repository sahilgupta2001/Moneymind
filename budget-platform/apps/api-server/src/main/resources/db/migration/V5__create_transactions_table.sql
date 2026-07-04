CREATE TABLE IF NOT EXISTS transactions
(
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT         NOT NULL REFERENCES users (id),
    wallet_id     BIGINT         NOT NULL REFERENCES wallets (id),
    to_wallet_id  BIGINT         REFERENCES wallets (id),
    category_id   BIGINT         REFERENCES categories (id),
    type          VARCHAR(20)    NOT NULL,
    amount        NUMERIC(19, 4) NOT NULL,
    description   VARCHAR(255),
    occurred_on   DATE           NOT NULL,
    created_at    TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMP      NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_transactions_user_id ON transactions (user_id);
CREATE INDEX idx_transactions_wallet_id ON transactions (wallet_id);
CREATE INDEX idx_transactions_category_id ON transactions (category_id);
CREATE INDEX idx_transactions_occurred_on ON transactions (occurred_on);
