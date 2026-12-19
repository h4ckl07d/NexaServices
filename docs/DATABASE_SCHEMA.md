# Nexa Services — Database Schema

All changes must go through Flyway migrations. Never use Hibernate auto-DDL (`spring.jpa.hibernate.ddl-auto=validate` in production).

## Tables

### `users`

```sql
CREATE TABLE users (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name    VARCHAR(100) NOT NULL,
    last_name     VARCHAR(100) NOT NULL,
    phone         VARCHAR(50),
    enabled       BOOLEAN NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

### `roles`

```sql
CREATE TABLE roles (
    id   SERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE   -- CUSTOMER | SUPPORT_AGENT | ADMIN
);
```

### `user_roles`

```sql
CREATE TABLE user_roles (
    user_id UUID    NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id INTEGER NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);
```

### `invoices`

```sql
CREATE TABLE invoices (
    id             UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id       UUID           NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    reference      VARCHAR(100)   NOT NULL UNIQUE,
    description    TEXT,
    amount         NUMERIC(12,2)  NOT NULL,
    status         VARCHAR(50)    NOT NULL DEFAULT 'DRAFT',  -- DRAFT | ISSUED | PAID | OVERDUE
    issued_at      DATE,
    due_at         DATE,
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ    NOT NULL DEFAULT now()
);

CREATE INDEX idx_invoices_owner ON invoices(owner_id);
```

### `documents`

```sql
CREATE TABLE documents (
    id           UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id     UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    display_name VARCHAR(255) NOT NULL,
    storage_path VARCHAR(500) NOT NULL,   -- relative path inside the lab storage root
    mime_type    VARCHAR(100),
    file_size    BIGINT,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_documents_owner ON documents(owner_id);
```

**Note:** `storage_path` is set by the backend, never by the client. In secure mode, the retrieval service resolves `storage_path` against the fixed `APP_DOCUMENT_ROOT` and rejects any normalised result that escapes that root. In vulnerable mode, a user-supplied path parameter is used directly — see `docs/VULNERABILITY_SCENARIOS.md`.

### `password_reset_tokens`

```sql
CREATE TABLE password_reset_tokens (
    id           UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id      UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash   VARCHAR(255) NOT NULL UNIQUE,  -- BCrypt hash of the raw token
    expires_at   TIMESTAMPTZ  NOT NULL,
    used         BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_prt_user ON password_reset_tokens(user_id);
```

**Secure behaviour:** `used` is set to `TRUE` on first consumption; subsequent requests with the same token are rejected. **Vulnerable behaviour:** the `used` flag is never set, allowing token replay.

### `support_tickets`

```sql
CREATE TABLE support_tickets (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    agent_id    UUID         REFERENCES users(id) ON DELETE SET NULL,
    subject     VARCHAR(255) NOT NULL,
    status      VARCHAR(50)  NOT NULL DEFAULT 'OPEN',  -- OPEN | IN_PROGRESS | RESOLVED | CLOSED
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_support_tickets_customer ON support_tickets(customer_id);
CREATE INDEX idx_support_tickets_agent    ON support_tickets(agent_id);
```

### `ticket_messages`

```sql
CREATE TABLE ticket_messages (
    id         UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    ticket_id  UUID        NOT NULL REFERENCES support_tickets(id) ON DELETE CASCADE,
    author_id  UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    body       TEXT        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_tmsg_ticket ON ticket_messages(ticket_id);
```

### `audit_logs`

```sql
CREATE TABLE audit_logs (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id    UUID         REFERENCES users(id) ON DELETE SET NULL,
    event_type  VARCHAR(100) NOT NULL,
    description TEXT,
    ip_address  VARCHAR(50),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_actor ON audit_logs(actor_id);
CREATE INDEX idx_audit_time  ON audit_logs(created_at);
```

## Flyway migration plan

| Version | Description |
|---|---|
| V1 | Create `users`, `roles`, `user_roles` |
| V2 | Create `invoices` |
| V3 | Create `documents` |
| V4 | Create `password_reset_tokens` |
| V5 | Create `support_tickets`, `ticket_messages` |
| V6 | Create `audit_logs` |
| V7 | Insert seed roles (`CUSTOMER`, `SUPPORT_AGENT`, `ADMIN`) |

| R__synthetic_development_data | Repeatable synthetic users, invoices, documents, support tickets, and messages; loaded only with `classpath:db/dev-seed` in development |

The repeatable development seed is placed in `db/dev-seed/` and activated only when that Flyway location is included. Production-like deployments omit the seed location.

## Synthetic development accounts

The seed creates three `CUSTOMER`, two `SUPPORT_AGENT`, and one `ADMIN` account using `.test` email addresses. The account list and shared initial development password are documented in [`DATABASE_SEED.md`](DATABASE_SEED.md). These development-only credentials must be rotated by the instructor before the accounts are used outside an isolated local environment. Do not reuse them in production. The seed stores BCrypt hashes and uses stable IDs with `ON CONFLICT DO NOTHING`, so reruns do not reset rotated passwords or overwrite existing records.
