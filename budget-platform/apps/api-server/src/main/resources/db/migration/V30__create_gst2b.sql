-- CA: GSTR-2B input-tax-credit (ITC) register + reconciliation status.
CREATE TABLE IF NOT EXISTS gst2b_entries
(
    id             BIGSERIAL PRIMARY KEY,
    user_id        BIGINT        NOT NULL,
    supplier_name  VARCHAR(200)  NOT NULL,
    gstin          VARCHAR(20),
    invoice_number VARCHAR(40),
    invoice_date   DATE,
    taxable_value  NUMERIC(19, 2) NOT NULL DEFAULT 0,
    gst_amount     NUMERIC(19, 2) NOT NULL DEFAULT 0,
    matched        BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMP     NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_gst2b_user ON gst2b_entries (user_id, invoice_date);
