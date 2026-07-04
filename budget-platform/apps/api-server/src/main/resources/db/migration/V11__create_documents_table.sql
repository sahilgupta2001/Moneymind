-- Receipt attachments for transactions. Files live on disk; this table holds metadata + the on-disk reference.
CREATE TABLE IF NOT EXISTS documents
(
    id             BIGSERIAL PRIMARY KEY,
    user_id        BIGINT       NOT NULL REFERENCES users (id),
    transaction_id BIGINT       NOT NULL REFERENCES transactions (id),
    original_name  VARCHAR(255) NOT NULL,
    stored_name    VARCHAR(255) NOT NULL,
    content_type   VARCHAR(100) NOT NULL,
    size_bytes     BIGINT       NOT NULL,
    created_at     TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_documents_user_txn ON documents (user_id, transaction_id);
