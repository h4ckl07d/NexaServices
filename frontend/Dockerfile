# -- Build stage -------------------------------------------------------------
# Build context is the repo root (see docker-compose.yml) so infra/nginx/nginx.conf
# can be copied into the runtime image.
FROM node:22-alpine AS build

WORKDIR /app

COPY frontend/package.json frontend/package-lock.json ./
# Normal lifecycle scripts are required for esbuild's platform binary.
RUN npm ci

COPY frontend/ ./
RUN npm run build

# -- Runtime stage - Nginx serves built assets and proxies API ---------------
FROM nginx:1.27-alpine AS runtime

# Copy SPA build output
COPY --from=build /app/dist /usr/share/nginx/html

# Copy Nginx config (includes /api/v1 and /actuator reverse proxy + SPA fallback)
COPY infra/nginx/nginx.conf /etc/nginx/nginx.conf

EXPOSE 80

HEALTHCHECK --interval=15s --timeout=5s --retries=5 --start-period=10s \
  CMD wget -q --spider http://127.0.0.1/ || exit 1
