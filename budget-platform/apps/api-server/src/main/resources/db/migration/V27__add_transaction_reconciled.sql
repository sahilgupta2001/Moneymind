-- Bank reconciliation: mark transactions as cleared against a bank statement.
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS reconciled BOOLEAN NOT NULL DEFAULT FALSE;
