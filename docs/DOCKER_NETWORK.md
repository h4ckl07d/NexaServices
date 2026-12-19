# Nexa Services — Docker Network and Isolation Model

## Objective

Isolate PostgreSQL and the backend from the student network. Only the Nginx frontend container is reachable by students.

## Network topology

```
                    ┌──────────────────────────────────────────────────────────────┐
Host machine        │  nexa_lab_net  (Docker bridge, internal)                      │
                    │                                                                │
 Student network ──►│  nginx          postgres       backend        mailpit          │
 port 443/80        │  :80/:443       :5432           :8080          :1025 (SMTP)    │
                    │  (host-mapped)  (internal)     (internal)      :8025 (web UI)  │
                    │                                                (host-mapped)   │
                    └──────────────────────────────────────────────────────────────┘
```

Mailpit's web UI (port 8025) is host-mapped so instructors can access it. The SMTP port (1025) is internal only — only the backend container connects to it. Mailpit must not be accessible from the public internet.

## Docker Compose services

### `nginx`

- Image: `nginx:alpine`
- Host ports: `443:443` (and `80:80` → redirect to 443)
- Networks: `nexa_lab_net`
- Volumes: React build artifacts (read-only), TLS certificates
- Proxies `/api/v1/*` to `http://backend:8080`

### `backend`

- Image: `nexaservices/backend`
- Exposes: `8080` on `nexa_lab_net` only (no host-port mapping in lab deployments)
- Networks: `nexa_lab_net`
- Environment variables:
  - `APP_MODE` — `SECURE` or `VULNERABLE`
  - `SPRING_DATASOURCE_URL`
  - `SPRING_DATASOURCE_USERNAME`
  - `SPRING_DATASOURCE_PASSWORD`
  - `APP_DOCUMENT_ROOT` — absolute path inside the container
  - `APP_SESSION_SECRET` (if applicable)
- Volumes: `nexa_documents:/app/documents` (synthetic lab files only)

### `postgres`

- Image: `postgres:16-alpine`
- Exposes: `5432` on `nexa_lab_net` only — **no host-port mapping in lab deployments**
- Networks: `nexa_lab_net`
- Volumes: `nexa_pgdata:/var/lib/postgresql/data`
- Environment variables from secrets (not in Git):
  - `POSTGRES_USER`
  - `POSTGRES_PASSWORD`
  - `POSTGRES_DB`

### `mailpit`

- Image: `axllent/mailpit`
- Exposes SMTP `1025` on `nexa_lab_net` only (no host binding)
- Exposes web UI `8025` to the host (instructor access only; restrict to instructor network if possible)
- Networks: `nexa_lab_net`
- No persistent volume needed for the lab (messages are ephemeral)
- Environment:
  - `MP_MAX_MESSAGES=200` (prevent unbounded growth)
  - `MP_SMTP_AUTH_ACCEPT_ANY=1` (no SMTP authentication required)
- Backend connects via `spring.mail.host=mailpit`, `spring.mail.port=1025`

## Named volumes

```yaml
volumes:
  nexa_pgdata:
  nexa_documents:
```

The `nexa_documents` volume holds only synthetic lab files (`.txt`, `.pdf` with dummy content). It does not mount any host directory containing real files.

## Sensitive host directory policy

No `bind` mount may reference:
- `/etc`
- `/home`
- `/root`
- `/var`
- Any host directory outside the project build output

## Lab vs. development

| Setting | Lab deployment | Local development |
|---|---|---|
| `nginx` host port | 443 | Vite dev server on 5173 |
| `backend` host port | None (internal only) | 8080 exposed for IDE debugging |
| `postgres` host port | None | Optional: 5433 for local DBA tools |
| Email | Mailpit on `nexa_lab_net` | Mailpit on `localhost:1025`, web UI `localhost:8025` |
| `APP_MODE` | Instructor-set | `SECURE` by default |
| TLS | Instructor-provided cert | Self-signed or plain HTTP |
| Vite proxy | N/A | `/api/v1 → http://localhost:8080` |

## Startup safety check

`StartupValidator` runs at application startup and:

1. Reads `APP_MODE`.
2. If `VULNERABLE`:
   a. Checks `server.address`; if set to `0.0.0.0` and no network restriction is detected, logs a `WARN` and may abort (configurable via `app.mode.unsafe-abort=true`).
   b. Logs `WARN: APPLICATION IS RUNNING IN VULNERABLE MODE — FOR AUTHORIZED LAB USE ONLY`.
3. If `SECURE`: logs `INFO: Application running in SECURE mode`.

The active mode is never echoed in HTTP response headers or the student UI.

## Nginx configuration highlights

```nginx
server {
    listen 80;
    return 301 https://$host$request_uri;
}

server {
    listen 443 ssl;

    location /api/v1/ {
        proxy_pass         http://backend:8080;
        proxy_set_header   Host              $host;
        proxy_set_header   X-Real-IP         $remote_addr;
        proxy_set_header   X-Forwarded-For   $proxy_add_x_forwarded_for;
        proxy_set_header   X-Forwarded-Proto $scheme;
    }

    location / {
        root   /usr/share/nginx/html;
        try_files $uri $uri/ /index.html;
    }
}
```

`X-Forwarded-Proto` allows Spring Security to treat the request as HTTPS for cookie `Secure` flag and HSTS purposes.

## Cookie and CSRF in same-origin setup

Because Nginx serves both the React assets and proxies the API, the browser sees everything on the same origin (`https://lab.nexaservices.internal`). This means:

- Session cookies can use `SameSite=Strict`.
- The CSRF cookie is readable by JavaScript (not `HttpOnly`) so Axios can send `X-XSRF-TOKEN`.
- No cross-origin preflight issues.
