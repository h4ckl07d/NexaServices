CREATE TABLE support_tickets (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    agent_id    UUID REFERENCES users(id) ON DELETE SET NULL,
    subject     VARCHAR(255) NOT NULL,
    status      VARCHAR(50) NOT NULL DEFAULT 'OPEN',
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_support_tickets_subject CHECK (length(trim(subject)) > 0),
    CONSTRAINT ck_support_tickets_status CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED'))
);

CREATE INDEX idx_support_tickets_customer ON support_tickets(customer_id);
CREATE INDEX idx_support_tickets_agent ON support_tickets(agent_id);
CREATE INDEX idx_support_tickets_status_updated ON support_tickets(status, updated_at DESC);

CREATE TABLE ticket_messages (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ticket_id  UUID NOT NULL REFERENCES support_tickets(id) ON DELETE CASCADE,
    author_id  UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    body       TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_ticket_messages_body CHECK (length(trim(body)) > 0)
);

CREATE INDEX idx_ticket_messages_ticket_created ON ticket_messages(ticket_id, created_at);
CREATE INDEX idx_ticket_messages_author ON ticket_messages(author_id);
