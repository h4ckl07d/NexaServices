CREATE TABLE invoices (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id    UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    reference   VARCHAR(100) NOT NULL UNIQUE,
    description TEXT,
    amount      NUMERIC(12, 2) NOT NULL,
    status      VARCHAR(50) NOT NULL DEFAULT 'DRAFT',
    issued_at   DATE,
    due_at      DATE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_invoices_amount_nonnegative CHECK (amount >= 0),
    CONSTRAINT ck_invoices_status CHECK (status IN ('DRAFT', 'ISSUED', 'PAID', 'OVERDUE')),
    CONSTRAINT ck_invoices_due_after_issue CHECK (due_at IS NULL OR issued_at IS NULL OR due_at >= issued_at)
);

CREATE INDEX idx_invoices_owner ON invoices(owner_id);
CREATE INDEX idx_invoices_owner_status ON invoices(owner_id, status);
