-- CA: TDS (Tax Deducted at Source) amount on a transaction.
-- On INCOME: TDS deducted from money you received (claimable credit, appears in 26AS).
-- On EXPENSE: TDS you deducted while paying (you must deposit it).
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS tds_amount NUMERIC(19, 4);
