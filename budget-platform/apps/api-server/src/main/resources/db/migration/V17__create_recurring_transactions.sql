-- Recurring transactions: templates that auto-generate real transactions on a schedule
-- (salary, rent, subscriptions). A daily job materializes any that are due, catching up on
-- missed periods, then advances next_run_date. next_run_date + active drive the due query.
CREATE TABLE IF NOT EXISTS recurring_transactions
(
    id             BIGSERIAL PRIMARY KEY,
    user_id        BIGINT         NOT NULL REFERENCES users (id),
    type           VARCHAR(20)    NOT NULL,
    wallet_id      BIGINT         NOT NULL,
    to_wallet_id   BIGINT,
    category_id    BIGINT,
    amount         NUMERIC(19, 4) NOT NULL,
    description    VARCHAR(255),
    frequency      VARCHAR(20)    NOT NULL,
    interval_count INT            NOT NULL DEFAULT 1,
    start_date     DATE           NOT NULL,
    next_run_date  DATE           NOT NULL,
    end_date       DATE,
    active         BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMP      NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_recurring_user ON recurring_transactions (user_id);
CREATE INDEX idx_recurring_due ON recurring_transactions (active, next_run_date);
