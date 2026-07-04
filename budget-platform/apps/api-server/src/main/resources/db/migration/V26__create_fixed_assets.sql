-- CA: fixed asset register for depreciation schedules (straight-line).
CREATE TABLE IF NOT EXISTS fixed_assets
(
    id                BIGSERIAL PRIMARY KEY,
    user_id           BIGINT        NOT NULL,
    name              VARCHAR(150)  NOT NULL,
    cost              NUMERIC(19, 2) NOT NULL,
    purchase_date     DATE          NOT NULL,
    useful_life_years INTEGER       NOT NULL,
    salvage_value     NUMERIC(19, 2) NOT NULL DEFAULT 0,
    created_at        TIMESTAMP     NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_fixed_assets_user ON fixed_assets (user_id, purchase_date);
