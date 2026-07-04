-- CA: tax notices & litigation tracker (IT/GST/ROC notices with response deadlines).
CREATE TABLE IF NOT EXISTS notices
(
    id               BIGSERIAL PRIMARY KEY,
    user_id          BIGINT        NOT NULL,
    title            VARCHAR(200)  NOT NULL,
    category         VARCHAR(20)   NOT NULL,   -- INCOME_TAX | GST | ROC | OTHER
    reference_number VARCHAR(80),
    authority        VARCHAR(150),
    received_date    DATE,
    due_date         DATE,
    amount           NUMERIC(19, 2),
    status           VARCHAR(12)   NOT NULL DEFAULT 'OPEN', -- OPEN | RESPONDED | CLOSED
    notes            VARCHAR(1000),
    created_at       TIMESTAMP     NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_notices_user ON notices (user_id, due_date);
