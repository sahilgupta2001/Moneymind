CREATE TABLE IF NOT EXISTS budgets
(
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT         NOT NULL REFERENCES users (id),
    category_id   BIGINT         NOT NULL REFERENCES categories (id),
    amount        NUMERIC(19, 4) NOT NULL,
    period        VARCHAR(20)    NOT NULL,
    created_at    TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMP      NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_budgets_user_category UNIQUE (user_id, category_id)
);

CREATE INDEX idx_budgets_user_id ON budgets (user_id);
