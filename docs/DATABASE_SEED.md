# Database Seed Data

The Nexa Services lab ships with automatic synthetic seed data for a realistic training environment.

## Default behavior (Docker lab)

When starting with the standard Docker Compose flow, the backend loads Flyway migrations from:

- `classpath:db/migration` (schema)
- `classpath:db/dev-seed` (synthetic seed)

This means a fresh deployment automatically creates schema + synthetic lab data. No manual SQL import is required.

## What the seed creates

The repeatable seed (`backend/src/main/resources/db/dev-seed/R__synthetic_development_data.sql`) creates synthetic:

- Users/roles: 3 customers, 2 support agents, 1 admin
- Invoices distributed across customers
- Document metadata records
- Support tickets and ticket messages

The application also ensures physical synthetic document files exist on startup for seeded document records (under `APP_DOCUMENT_ROOT`), so document-download scenarios work on a fresh lab.

## Synthetic accounts

See [DEMO_ACCOUNTS.md](DEMO_ACCOUNTS.md) for the lab credentials.

All seeded accounts are synthetic and for isolated local training only.

## Idempotency and local changes

- The seed uses stable IDs and idempotent insert/update patterns (`ON CONFLICT ...`) where appropriate.
- Reapplying the seed should not duplicate records.
- If local data is modified during an exercise, use the reset procedure below to return to a known-good baseline.

## Reset procedure

To fully reset database and stored synthetic documents:

```bash
docker compose down -v
docker compose up --build
```

This removes Docker volumes (including Postgres data and document storage), then recreates the lab from migrations + seed.

## Local development note (optional)

For contributor/local runs outside the standard lab flow, the seed is loaded only when `db/dev-seed` is included in Flyway locations (for example via `SPRING_FLYWAY_LOCATIONS=classpath:db/migration,classpath:db/dev-seed`).
