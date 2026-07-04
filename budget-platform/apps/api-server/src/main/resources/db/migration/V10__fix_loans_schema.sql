-- Recreates loans table with correct schema (initial V9 used wrong column types and missing defaults)
DROP TABLE IF EXISTS loans;

CREATE TABLE IF NOT EXISTS loans
(
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT         NOT NULL REFERENCES users (id),
    borrower    VARCHAR(255)   NOT NULL,
    amount      NUMERIC(19, 4) NOT NULL,
    repaid      NUMERIC(19, 4) NOT NULL DEFAULT 0,
    status      VARCHAR(20)    NOT NULL DEFAULT 'OUTSTANDING',
    lent_date   DATE           NOT NULL,
    due_date    DATE,
    notes       VARCHAR(500),
    created_at  TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP      NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_loans_user_id ON loans (user_id);
