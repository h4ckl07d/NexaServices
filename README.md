# Nexa Services

**Nexa Services** is a fictional business-management platform used as an isolated cybersecurity training target. It provides customer registration, authentication, profile management, invoice management, document upload/download, support tickets, and administrative workflows.

The application has two instructor-controlled modes:
- **SECURE**: Uses corrected, production-grade implementations
- **VULNERABLE**: Enables four explicitly scoped training weaknesses for authorized penetration testing

⚠️ **This application is deliberately vulnerable in training scenarios. Never expose it to the public internet.**

---

## Architecture

- **Backend**: Java 25, Spring Boot 4.2.0, PostgreSQL, Flyway migrations
- **Frontend**: React 19, TypeScript, Vite, TanStack Query, React Hook Form, Zod, Tailwind CSS
- **Deployment**: Docker Compose with isolated network
- **Authentication**: Server-side HTTP sessions with CSRF protection
- **Rate Limiting**: Bucket4j in-memory buckets
- **Email**: Mailpit (SMTP simulator with web UI)

---

## Prerequisites

### Required Tools

1. **Java Development Kit (JDK) 25**
   - Download from: https://www.oracle.com/java/technologies/downloads/
   - Verify: `java --version` (should show 25.x.x)

2. **Apache Maven 3.9+**
   - Download from: https://maven.apache.org/download.cgi
   - Or install via Chocolatey: `choco install maven`
   - Verify: `mvn --version`

3. **Node.js 22.x LTS**
   - Download from: https://nodejs.org/
   - Includes npm (10.x+)
   - Verify: `node --version` and `npm --version`

4. **Docker Desktop** (for lab deployment)
   - Download from: https://www.docker.com/products/docker-desktop
   - Verify: `docker --version` and `docker-compose --version`

5. **Git**
   - Download from: https://git-scm.com/downloads
   - Verify: `git --version`

---

## Local Development Setup

### 1. Clone the Repository

```bash
git clone <repository-url>
cd NexaServices
```

### 2. Backend Setup

```bash
cd backend

# Install dependencies and compile
mvn clean install

# Run tests
mvn test

# Run the application (requires PostgreSQL running)
mvn spring-boot:run
```

**Backend runs on**: `http://localhost:8080`

**Health check**: `http://localhost:8080/api/v1/health`

### 3. Frontend Setup

```bash
cd frontend

# Install dependencies
npm install

# Run development server
npm run dev

# Run linter
npm run lint

# Run type check
npm run type-check

# Run tests
npm test

# Build for production
npm run build
```

**Frontend dev server runs on**: `http://localhost:5173`

The Vite dev server proxies `/api/v1/*` requests to the backend at `http://localhost:8080`.

### 4. Database Setup (Local Development)

Install and start PostgreSQL 16:

```bash
# Windows (via Chocolatey)
choco install postgresql16

# macOS (via Homebrew)
brew install postgresql@16

# Start PostgreSQL service
# Windows: Check Services app or pg_ctl
# macOS: brew services start postgresql@16
```

Create the database:

```sql
CREATE DATABASE nexadb;
CREATE USER nexauser WITH PASSWORD 'changeme';
GRANT ALL PRIVILEGES ON DATABASE nexadb TO nexauser;
```

Flyway migrations run automatically on application startup.

---

## Lab Deployment (Docker Compose)

### 1. Configure Environment

Copy the example environment file and customize:

```bash
cp .env.example .env
```

Edit `.env`:

```env
# SECURE (default) or VULNERABLE (instructor-authorized lab only)
APP_MODE=SECURE

# Database credentials (change in production)
POSTGRES_DB=nexadb
POSTGRES_USER=nexauser
POSTGRES_PASSWORD=change-me-in-lab

# Application base URL
APP_BASE_URL=http://localhost:8080

# Host ports
NGINX_HOST_PORT=8080           # Student-facing
MAILPIT_UI_PORT=8025           # Instructor-only
```

### 2. Build and Start Services

```bash
# Build all services
docker-compose build

# Start the full stack
docker-compose up -d

# View logs
docker-compose logs -f

# Stop services
docker-compose down
```

### 3. Access the Application

- **Student-facing UI**: http://localhost:8080
- **Mailpit web UI** (instructor only): http://localhost:8025
- **Backend health**: http://localhost:8080/api/v1/health

### 4. Seed Data

The database is seeded automatically with:
- 5 customers
- 2 support agents
- 1 administrator
- Sample invoices, documents, and tickets

All seed credentials are documented in `docs/CREDENTIALS.md` (Git-ignored).

Default admin credentials:
- **Email**: `admin@lab.nexaservices.internal`
- **Password**: See `docs/CREDENTIALS.md` after first deployment

---

## Development Workflow

### Running Tests

```bash
# Backend unit and integration tests
cd backend
mvn test

# Frontend unit tests
cd frontend
npm test

# Frontend tests in watch mode
npm run test:watch
```

### Code Quality

```bash
# Frontend linting
cd frontend
npm run lint

# Frontend type checking
npm run type-check

# Backend compilation (includes validation)
cd backend
mvn compile
```

### Database Migrations

Flyway migrations are located in `backend/src/main/resources/db/migration/`.

To create a new migration:

1. Create a new file: `V<number>__<description>.sql`
   - Example: `V8__add_notification_preferences.sql`
2. Write SQL DDL statements
3. Restart the application (migrations run on startup)

---

## Security Boundaries

### Isolation Rules

- **Network**: Only nginx exposes a host port. Backend and PostgreSQL are internal-only.
- **Data**: Use synthetic data exclusively. Never use real customer information.
- **Mode Control**: `APP_MODE` is set via environment variable at startup, not via public API.
- **Secrets**: Never commit `.env` or `docs/CREDENTIALS.md` to version control.

### Vulnerable Mode Safety

When `APP_MODE=VULNERABLE`:
- The application enables **only** the four documented training scenarios
- Each vulnerability is isolated in a dedicated service implementation
- The application still binds to `0.0.0.0` but only nginx is exposed to students
- Lab documents are synthetic and isolated within the Docker volume
- PostgreSQL credentials are lab-specific and inaccessible from the student network

**Instructor checklist before enabling VULNERABLE mode:**
1. Confirm isolated lab environment (no production network access)
2. Verify `.env` contains lab credentials only
3. Confirm student access is limited to nginx port (8080)
4. Document reset tokens and exploit payloads for student guidance

---

## Project Structure

```
NexaServices/
├── backend/                # Spring Boot application
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/nexaservices/
│   │   │   │   ├── auth/           # Authentication endpoints
│   │   │   │   ├── user/           # User profile management
│   │   │   │   ├── invoice/        # Invoice management
│   │   │   │   ├── document/       # Document upload/download
│   │   │   │   ├── support/        # Support tickets
│   │   │   │   ├── admin/          # Admin endpoints
│   │   │   │   ├── audit/          # Audit logging
│   │   │   │   ├── config/         # App configuration
│   │   │   │   ├── security/       # Spring Security config
│   │   │   │   ├── common/         # Shared utilities
│   │   │   │   └── exception/      # Global exception handling
│   │   │   └── resources/
│   │   │       ├── application.yml
│   │   │       ├── application-test.yml
│   │   │       └── db/migration/   # Flyway SQL migrations
│   │   └── test/                   # Backend tests
│   ├── Dockerfile
│   └── pom.xml
│
├── frontend/               # React application
│   ├── src/
│   │   ├── components/     # Reusable components
│   │   ├── pages/          # Page components
│   │   ├── services/       # API client modules
│   │   ├── hooks/          # Custom React hooks
│   │   ├── types/          # TypeScript type definitions
│   │   ├── test/           # Test utilities
│   │   ├── App.tsx
│   │   ├── main.tsx
│   │   └── index.css
│   ├── Dockerfile
│   ├── package.json
│   ├── vite.config.ts
│   ├── vitest.config.ts
│   └── tailwind.config.js
│
├── infra/
│   └── nginx/
│       └── nginx.conf      # Reverse proxy config
│
├── docs/
│   ├── API.md              # API documentation
│   ├── CREDENTIALS.md      # Seed credentials (Git-ignored)
│   ├── INSTRUCTOR_GUIDE.md # Lab setup guide
│   └── VULNERABILITY_SCENARIOS.md  # Training scenarios
│
├── docker-compose.yml      # Production-like lab deployment
├── docker-compose.dev.yml  # Dev override (exposes backend/db)
├── .env.example            # Environment template
├── .gitignore
└── README.md               # This file
```

---

## Troubleshooting

### Backend won't start

**Problem**: `Caused by: org.postgresql.util.PSQLException: Connection refused`

**Solution**: Ensure PostgreSQL is running and credentials in `.env` or `application.yml` are correct.

---

### Frontend can't reach backend

**Problem**: `AxiosError: Network Error` in browser console

**Solution**: 
- Verify backend is running on `http://localhost:8080`
- Check Vite proxy configuration in `frontend/vite.config.ts`
- Ensure `/api/v1` path is correct

---

### Docker Compose fails to start

**Problem**: `Error: port 8080 is already in use`

**Solution**:
```bash
# Stop conflicting services
docker-compose down

# Or change NGINX_HOST_PORT in .env
NGINX_HOST_PORT=8081
```

---

### Flyway migration errors

**Problem**: `FlywayException: Validate failed: Migrations have failed validation`

**Solution**:
```bash
# Reset database (⚠️ deletes all data)
docker-compose down -v
docker-compose up -d postgres

# Or connect to PostgreSQL and run:
DROP SCHEMA public CASCADE;
CREATE SCHEMA public;
GRANT ALL ON SCHEMA public TO nexauser;
```

---

## Additional Resources

- **Spring Boot 4.2 Documentation**: https://docs.spring.io/spring-boot/docs/4.2.0/reference/html/
- **React 19 Documentation**: https://react.dev/
- **TanStack Query**: https://tanstack.com/query/latest
- **Vite**: https://vite.dev/
- **Tailwind CSS**: https://tailwindcss.com/
- **Flyway**: https://flywaydb.org/documentation/

---

## License

This project is for educational purposes only. Not for production use.
