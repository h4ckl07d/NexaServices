# Synthetic development database seed

The seed is separate from normal Flyway migrations. The standard configuration loads only `classpath:db/migration`, creating the schema and roles without sample users or records. The development Compose override adds `classpath:db/dev-seed`, containing the repeatable `R__synthetic_development_data.sql` migration.

Start the development stack with:

```powershell
Copy-Item .env.example .env
# Set a local-only POSTGRES_PASSWORD in .env before starting the stack.
docker compose -f docker-compose.yml -f docker-compose.dev.yml up --build
```

Flyway applies the seed when the backend starts. As a repeatable migration, it runs again when its SQL changes. Stable UUIDs and `ON CONFLICT DO NOTHING` make reruns idempotent and preserve local edits, including rotated passwords. To opt in when running the backend outside Compose, set:

```text
SPRING_FLYWAY_LOCATIONS=classpath:db/migration,classpath:db/dev-seed
```

## Synthetic accounts

| Role | Email |
|---|---|
| CUSTOMER | `amina.yusuf@customers.example.test` |
| CUSTOMER | `chidi.okafor@customers.example.test` |
| CUSTOMER | `zainab.bello@customers.example.test` |
| SUPPORT_AGENT | `tomi.adebayo@agents.example.test` |
| SUPPORT_AGENT | `bisi.okon@agents.example.test` |
| ADMIN | `nexa.admin@example.test` |

All six accounts share this temporary, synthetic development password:

```text
NexaDev-ChangeMe-Immediately!
```

**Instructor action required:** rotate every seeded account password before allowing access beyond an isolated local development machine or distributing the accounts to learners. The seed stores the BCrypt hash, not the plaintext. When auth endpoints are available, rotate through the supported password management flow. Until then, update `users.password_hash` with a BCrypt hash generated out of band. Never store production passwords in source code or migrations.

Each customer has three invoices, two documents, and two assigned support tickets. Every ticket has a customer message and an agent response. All names, email addresses, invoice details, documents, and messages are synthetic.
