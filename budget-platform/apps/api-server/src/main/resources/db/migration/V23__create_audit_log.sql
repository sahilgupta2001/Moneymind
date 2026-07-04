-- Statutory edit log / audit trail (append-only): who changed what, when, on the books.
-- Required for company accounting software (Companies (Accounts) Rules, Rule 11(g)).
CREATE TABLE IF NOT EXISTS audit_log
(
    id          BIGSERIAL PRIMARY KEY,
    event_id    VARCHAR(36)  NOT NULL UNIQUE,
    user_id     BIGINT       NOT NULL,
    event_type  VARCHAR(40)  NOT NULL,
    entity_type VARCHAR(30),
    entity_id   BIGINT,
    summary     VARCHAR(500),
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_log_user ON audit_log (user_id, created_at);
