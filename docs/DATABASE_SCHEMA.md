# Database Schema

Nexa Services uses PostgreSQL with Flyway-managed schema migrations. The application runs with schema validation (no Hibernate auto-DDL).

## Schema management

- Schema migrations: `backend/src/main/resources/db/migration/` (Flyway).
- Synthetic seed migration: `backend/src/main/resources/db/dev-seed/R__synthetic_development_data.sql` (loaded by the base Docker lab configuration; also usable in local dev when that location is included).
- Primary keys for externally addressable records are UUIDs.
- Monetary values use `NUMERIC(12,2)` in the database and `BigDecimal` in Java.

## Core tables

### `users`
Stores user accounts (customers, support agents, admins).

- `id` UUID PK
- `email` unique, normalized
- `password_hash` BCrypt hash
- `first_name`, `last_name`, `phone`
- `enabled` boolean
- timestamps

### `roles` / `user_roles`
Role-based access control.

- `roles.name` in (`CUSTOMER`, `SUPPORT_AGENT`, `ADMIN`)
- `user_roles` join table (`user_id`, `role_id`)

### `invoices`
Customer invoices.

- `id` UUID PK
- `owner_id` FK -> `users(id)`
- `reference` unique business reference
- `description`
- `amount` `NUMERIC(12,2)`
- `status` (`DRAFT`, `ISSUED`, `PAID`, `OVERDUE`)
- `issued_at`, `due_at`, timestamps
- index on `owner_id`

### `documents`
Document metadata for stored files.

- `id` UUID PK
- `owner_id` FK -> `users(id)`
- `display_name` (user-facing name)
- `storage_path` server-generated path relative/storage identifier under the configured document root
- `mime_type`, `file_size`
- `created_at`
- index on `owner_id`

`storage_path` is assigned by the backend and must not be derived from client-supplied filesystem paths.

### `password_reset_tokens`
Password reset token records.

- `id` UUID PK
- `user_id` FK -> `users(id)`
- `token_hash` (hashed token value)
- `expires_at`
- `used` boolean (single-use marker; default `FALSE`)
- `created_at`

The application must not persist raw reset tokens in ordinary logs or API responses.

### `support_tickets` / `ticket_messages`
Support workflow records.

- `support_tickets`: owner, subject, status, assignee/agent fields, timestamps
- `ticket_messages`: ticket FK, author FK, body, created timestamp
- indexes on ticket ownership/lookup fields as defined by migrations

### `audit_logs`
Security-relevant audit events.

- actor/user reference (nullable where appropriate)
- event type
- details/metadata
- timestamp

Audit records must not contain secrets, raw reset tokens, session IDs, or passwords.

## Seed and reset behavior

- Fresh Docker lab startup applies schema migrations and synthetic seed data automatically.
- The seed includes synthetic customers, support agents, admin, invoices, documents, and ticket/messages.
- The application also ensures physical synthetic document files exist at startup for seeded document records.
- To reset the database and stored documents to the seeded state, run `docker compose down -v` and then `docker compose up --build`.

See [DATABASE_SEED.md](DATABASE_SEED.md) for seed details and [DEMO_ACCOUNTS.md](DEMO_ACCOUNTS.md) for synthetic credentials.
