# Backend API and package conventions

Backend code follows the approved domain package layout under `com.nexaservices`: domain packages own their controller, service, repository, and `dto` types; cross-cutting concerns live in `common`, `config`, `security`, `exception`, and `audit`.

## Request and response types

- Keep request and response DTOs in the owning domain's `dto` package. Use Java records for simple immutable transport data.
- Put Jakarta Bean Validation constraints on request DTO fields or record components (`@NotBlank`, `@Email`, `@Size`, and numeric bounds as appropriate), and annotate controller request parameters with `@Valid`.
- Return DTOs from controllers and services. Do not serialize JPA entities or repository results directly.
- Use `PageResponse<T>` for page content and metadata. Reject invalid page numbers and sizes before querying repositories.

## Errors and health

- `GlobalExceptionHandler` converts validation and application exceptions to `ErrorResponse` with `status`, `error`, `message`, and an ISO-8601 timestamp.
- Error messages sent to clients must not contain stack traces, SQL, credentials, or other internal details. Log unexpected exceptions on the server.
- `/api/v1/health` is public and reports service and database availability without exposing connection details.

## Configuration and cross-cutting services

- Bind environment-controlled settings through `AppProperties` and `application.yml`; do not read environment variables ad hoc in controllers.
- Use constructor injection for Spring-managed dependencies.
- Record security-relevant events through `AuditService`. Keep audit persistence models inside the audit package; do not expose them through controllers.
