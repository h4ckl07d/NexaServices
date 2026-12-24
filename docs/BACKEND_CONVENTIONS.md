# Backend Conventions

## Packaging
- Feature-oriented packages under `com.nexaservices` (`auth`, `user`, `invoice`, `document`, `support`, `admin`, `audit`, `config`, `security`, `common`, `exception`).
- Keep controllers thin: HTTP mapping/validation/auth context only.
- Put business rules and authorization checks in services.

## API and DTOs
- Base path: `/api/v1`.
- Return DTOs/response records, never JPA entities.
- Use consistent error responses via centralized exception handling.
- Validate request payloads at the boundary (`@Valid`, Jakarta constraints).

## Security and safety (lab model)
- This is a deliberately vulnerable training lab, but vulnerabilities must remain limited to the documented scenarios and boundaries.
- Do not add raw password-reset tokens to API responses or ordinary logs.
- Keep auth/session/CSRF/RBAC/input validation/audit controls intact except where an intentional training weakness is explicitly implemented.
- Never trust client-supplied identity/role/ownership fields for authorization.

## Persistence
- Flyway migrations own schema changes.
- No Hibernate auto-DDL in runtime profiles.
- Use UUID identifiers for externally addressable records.
- Use `BigDecimal` for money (`NUMERIC(12,2)`).

## Testing
- Prefer focused tests first, then broader suites.
- Backend tests use the test profile (H2 + test schema) unless a test explicitly requires another setup.
- Do not claim scenario behavior is fixed/validated without running the relevant tests.
