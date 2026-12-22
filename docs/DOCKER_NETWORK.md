# Docker Network / Runtime Notes (Superseded)

This document is superseded by [DEPLOYMENT.md](DEPLOYMENT.md), which describes the current self-contained Docker Compose lab model.

## Current model (summary)

- Start with: `docker compose up --build`
- Published localhost-only ports:
  - App: `http://localhost:8080` (`NGINX_HOST_PORT`)
  - Mailpit UI: `http://localhost:8025` (`MAILPIT_UI_PORT`)
- Internal-only services: backend, postgres, Mailpit SMTP
- No `APP_MODE` and no secure/vulnerable switching
- Synthetic seed data loads automatically on fresh deployment

## Safety note

The lab is deliberately vulnerable and must run only in an isolated local/lab environment. Do not expose it to public networks.
