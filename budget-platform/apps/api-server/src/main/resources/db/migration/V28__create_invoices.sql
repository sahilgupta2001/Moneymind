-- CA: GST invoicing + receivables.
CREATE TABLE IF NOT EXISTS invoices
(
    id             BIGSERIAL PRIMARY KEY,
    user_id        BIGINT        NOT NULL,
    invoice_number VARCHAR(40)   NOT NULL,
    customer_name  VARCHAR(200)  NOT NULL,
    invoice_date   DATE          NOT NULL,
    due_date       DATE,
    status         VARCHAR(10)   NOT NULL DEFAULT 'UNPAID', -- UNPAID | PAID
    notes          VARCHAR(500),
    subtotal       NUMERIC(19, 2) NOT NULL DEFAULT 0,
    tax_total      NUMERIC(19, 2) NOT NULL DEFAULT 0,
    total          NUMERIC(19, 2) NOT NULL DEFAULT 0,
    created_at     TIMESTAMP     NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_invoices_user ON invoices (user_id, invoice_date);

CREATE TABLE IF NOT EXISTS invoice_items
(
    id          BIGSERIAL PRIMARY KEY,
    invoice_id  BIGINT        NOT NULL REFERENCES invoices (id) ON DELETE CASCADE,
    description VARCHAR(300)  NOT NULL,
    quantity    NUMERIC(19, 3) NOT NULL DEFAULT 1,
    unit_price  NUMERIC(19, 2) NOT NULL DEFAULT 0,
    gst_rate    NUMERIC(5, 2)  NOT NULL DEFAULT 0
);
CREATE INDEX idx_invoice_items_invoice ON invoice_items (invoice_id);
