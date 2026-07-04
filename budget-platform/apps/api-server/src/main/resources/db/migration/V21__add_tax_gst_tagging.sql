-- CA Phase 1: tax / GST tagging on categories (defaults) and transactions (actuals).
-- gst_rate is a percentage (e.g. 18.00). deduction_section is an Income-Tax section (e.g. '80C').

ALTER TABLE categories ADD COLUMN IF NOT EXISTS gst_rate NUMERIC(5, 2);
ALTER TABLE categories ADD COLUMN IF NOT EXISTS hsn_sac VARCHAR(20);
ALTER TABLE categories ADD COLUMN IF NOT EXISTS deduction_section VARCHAR(20);

ALTER TABLE transactions ADD COLUMN IF NOT EXISTS gst_rate NUMERIC(5, 2);
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS hsn_sac VARCHAR(20);
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS deduction_section VARCHAR(20);
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS business_expense BOOLEAN NOT NULL DEFAULT FALSE;
