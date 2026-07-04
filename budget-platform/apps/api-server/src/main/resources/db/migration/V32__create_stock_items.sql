-- CA: inventory / stock register with weighted-average cost valuation.
CREATE TABLE IF NOT EXISTS stock_items
(
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT        NOT NULL,
    name       VARCHAR(150)  NOT NULL,
    sku        VARCHAR(60),
    unit       VARCHAR(20)   NOT NULL DEFAULT 'PCS',
    quantity   NUMERIC(19, 3) NOT NULL DEFAULT 0,
    unit_cost  NUMERIC(19, 2) NOT NULL DEFAULT 0,
    created_at TIMESTAMP     NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_stock_items_user ON stock_items (user_id, name);
