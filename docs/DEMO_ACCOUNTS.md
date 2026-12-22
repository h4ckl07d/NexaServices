# Demo Accounts (Synthetic Lab Data)

These credentials are **synthetic local-lab accounts** created by the automatic database seed. They exist only for the Nexa Services training lab.

- Do not use these credentials on any real system.
- Do not reuse these passwords outside an isolated local lab.
- The seed is intended for fresh or idempotent lab initialization; resetting the lab with `docker compose down -v` returns the environment to the seeded state.

## Accounts

| Role | Email | Password | Notes |
|---|---|---|---|
| CUSTOMER | `amina.yusuf@customers.example.test` | Shared lab password below | Synthetic customer with seeded invoices, documents, and tickets |
| CUSTOMER | `chidi.okafor@customers.example.test` | Shared lab password below | Synthetic customer with seeded invoices, documents, and tickets |
| CUSTOMER | `zainab.bello@customers.example.test` | Shared lab password below | Synthetic customer with seeded invoices, documents, and tickets |
| SUPPORT_AGENT | `tomi.adebayo@agents.example.test` | Shared lab password below | Synthetic support agent assigned to seeded tickets |
| SUPPORT_AGENT | `bisi.okon@agents.example.test` | Shared lab password below | Synthetic support agent assigned to seeded tickets |
| ADMIN | `nexa.admin@example.test` | Shared lab password below | Synthetic administrator account |

Shared initial password for all six seeded accounts:

```text
NexaDev-ChangeMe-Immediately!
```

## Password reset lab note

Password-reset testing uses the normal Mailpit inbox at http://localhost:8025. The reset email contains the lab link for the selected synthetic account. Raw reset tokens are not exposed by API responses or ordinary application logs.

For instructor-only scenario context, see [VULNERABILITY_SCENARIOS.md](VULNERABILITY_SCENARIOS.md).
