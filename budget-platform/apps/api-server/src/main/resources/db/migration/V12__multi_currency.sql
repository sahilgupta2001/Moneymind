-- Phase 14: Multi-Currency (Full FX with conversion).

-- 1. Each user picks a base / reporting currency. Existing rows default to USD.
ALTER TABLE users ADD COLUMN base_currency VARCHAR(3) NOT NULL DEFAULT 'USD';

-- 2. Per-user directed exchange rates: 1 unit of from_currency = rate units of to_currency.
--    The inverse pair is derived automatically (1 / rate) when not stored explicitly.
CREATE TABLE IF NOT EXISTS exchange_rates
(
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT        NOT NULL REFERENCES users (id),
    from_currency VARCHAR(3)    NOT NULL,
    to_currency   VARCHAR(3)    NOT NULL,
    rate          NUMERIC(19, 8) NOT NULL,
    updated_at    TIMESTAMP     NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_exchange_rate UNIQUE (user_id, from_currency, to_currency)
);

CREATE INDEX idx_exchange_rates_user ON exchange_rates (user_id);

-- 3. Cross-currency transfers credit the destination wallet in *its* currency.
--    to_amount holds that converted figure (NULL for same-currency transfers / non-transfers).
ALTER TABLE transactions ADD COLUMN to_amount NUMERIC(19, 4);
