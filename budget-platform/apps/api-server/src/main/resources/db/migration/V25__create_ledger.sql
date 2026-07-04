-- Phase 0: double-entry foundation. Chart of accounts + journal (entries + balanced lines).
-- Journal entries are a projection of transactions (auto-posted) plus future manual entries.
-- Lines are stored in the user's base currency so the trial balance always balances.

CREATE TABLE IF NOT EXISTS ledger_accounts
(
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT       NOT NULL,
    code         VARCHAR(40),
    name         VARCHAR(150) NOT NULL,
    account_type VARCHAR(12)  NOT NULL,   -- ASSET | LIABILITY | EQUITY | INCOME | EXPENSE
    group_name   VARCHAR(60),
    wallet_id    BIGINT,
    category_id  BIGINT,
    system_flag  BOOLEAN      NOT NULL DEFAULT FALSE,
    archived     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMP    NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_ledger_accounts_user ON ledger_accounts (user_id);
CREATE INDEX idx_ledger_accounts_wallet ON ledger_accounts (user_id, wallet_id);
CREATE INDEX idx_ledger_accounts_category ON ledger_accounts (user_id, category_id);

CREATE TABLE IF NOT EXISTS journal_entries
(
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    entry_date  DATE         NOT NULL,
    narration   VARCHAR(500),
    source_type VARCHAR(20)  NOT NULL,   -- TRANSACTION | MANUAL | OPENING
    source_id   BIGINT,
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_journal_entries_user ON journal_entries (user_id, entry_date);
CREATE INDEX idx_journal_entries_source ON journal_entries (user_id, source_type, source_id);

CREATE TABLE IF NOT EXISTS journal_lines
(
    id         BIGSERIAL PRIMARY KEY,
    entry_id   BIGINT        NOT NULL REFERENCES journal_entries (id) ON DELETE CASCADE,
    account_id BIGINT        NOT NULL,
    debit      NUMERIC(19, 4) NOT NULL DEFAULT 0,
    credit     NUMERIC(19, 4) NOT NULL DEFAULT 0
);
CREATE INDEX idx_journal_lines_entry ON journal_lines (entry_id);
CREATE INDEX idx_journal_lines_account ON journal_lines (account_id);
