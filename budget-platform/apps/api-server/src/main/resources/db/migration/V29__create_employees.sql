-- CA: payroll — employee salary structure for monthly payroll computation.
CREATE TABLE IF NOT EXISTS employees
(
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT        NOT NULL,
    name         VARCHAR(150)  NOT NULL,
    basic_salary NUMERIC(19, 2) NOT NULL DEFAULT 0,
    hra          NUMERIC(19, 2) NOT NULL DEFAULT 0,
    allowances   NUMERIC(19, 2) NOT NULL DEFAULT 0,
    monthly_tds  NUMERIC(19, 2) NOT NULL DEFAULT 0,
    active       BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMP     NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_employees_user ON employees (user_id);
