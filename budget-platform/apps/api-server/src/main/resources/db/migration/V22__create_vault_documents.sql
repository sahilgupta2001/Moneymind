-- CA Phase 1: standalone document vault (Form 16, 26AS, bank statements, invoices, ITR, etc.),
-- separate from per-transaction receipts. Files live on disk; this table holds metadata.
CREATE TABLE IF NOT EXISTS vault_documents
(
    id             BIGSERIAL PRIMARY KEY,
    user_id        BIGINT       NOT NULL REFERENCES users (id),
    doc_type       VARCHAR(30)  NOT NULL,   -- FORM16 | FORM26AS | BANK_STATEMENT | INVOICE | GST_RETURN | ITR | OTHER
    label          VARCHAR(200),
    financial_year VARCHAR(9),              -- e.g. "2024-25"
    original_name  VARCHAR(255) NOT NULL,
    stored_name    VARCHAR(255) NOT NULL,
    content_type   VARCHAR(100) NOT NULL,
    size_bytes     BIGINT       NOT NULL,
    created_at     TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_vault_documents_user ON vault_documents (user_id, created_at);
