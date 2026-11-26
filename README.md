# SkillTro

SkillTro is split into a React + Vite frontend and a Java 17 / Spring Boot REST API. The backend uses Spring Data JPA, Flyway-managed schema migrations, file-backed H2 for local use, cookie sessions, and explainable worker-to-opportunity matching.

## Project layout

```text
skilltro/
  frontend/       React and Vite app; Vercel project root
  backend/        Spring Boot app, Maven wrapper, and Dockerfile; Render root
  data/           Local H2 database files (ignored by Git)
  README.md
```

The existing H2 database remains in the root `data/` folder. The backend's default JDBC path is `../data/skilltro` when started with `backend/` as its working directory, so moving the source code does not reset local user data.

## Requirements

- Java 17 or later
- Node.js 20 or later and npm

Local development does not require PostgreSQL, Supabase, or Docker.

## Run locally on Windows

Open a PowerShell window for the backend:

```powershell
Set-Location C:\Users\chviv\skilltro\backend
$env:JAVA_HOME = 'C:\Users\chviv\.jdks\openjdk-25.0.1'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
$env:SPRING_PROFILES_ACTIVE = 'local'
.\mvnw.cmd spring-boot:run
```

If Java is installed elsewhere, set `JAVA_HOME` to that JDK's folder instead. The API is at `http://localhost:8080/api`. The H2 console is at `http://localhost:8080/h2-console`; use JDBC URL `jdbc:h2:file:../data/skilltro;DB_CLOSE_ON_EXIT=FALSE`, username `sa`, and a blank password by default. The console is enabled only for the local profile and disallows remote browser access.

Open a second PowerShell window for the frontend:

```powershell
Set-Location C:\Users\chviv\skilltro\frontend
npm ci
npm run dev
```

Open `http://localhost:5173`. Vite proxies `/api` requests to the backend at port 8080. Local frontend calls use `/api`; no `VITE_API_BASE_URL` override is needed.

## H2 database and demo data

- `backend/src/main/resources/application.properties` contains shared settings. `application-local.properties` configures H2 and the local-only console.
- `backend/.env.example` lists local backend environment settings. Spring Boot does not read this example file automatically.
- `H2_DATABASE_URL`, `H2_DATABASE_USERNAME`, and `H2_DATABASE_PASSWORD` can override the local datasource. Defaults use the existing root `data/skilltro.mv.db` file, username `sa`, and an empty password.
- Flyway is the only schema creator/upgrader. The migration is in `backend/src/main/resources/db/migration/V1__initial_schema.sql`; Hibernate validates the schema.
- The startup seeder is idempotent and creates fictional demo workers, employers, opportunities, evidence, assessments, and match snapshots. Demo records are labeled as fictional scenario data; they are not verified credentials, endorsements, real openings, or hiring outcomes.

## Deploy

### Vercel frontend

Import the Git repository into Vercel and set **Root Directory** to `frontend`. Use the Vite preset, install command `npm ci`, build command `npm run build`, and output directory `dist`. Add Production environment variable `VITE_API_BASE_URL` with the public backend URL ending in `/api`, for example:

```text
https://<your-render-service>.onrender.com/api
```

The SPA fallback is configured in `frontend/vercel.json`.

### Render backend

Create a Docker Web Service from the same repository and set **Root Directory** to `backend`. The Dockerfile builds the Maven application. For the H2 demo deployment, configure these environment variables in Render:

```text
SPRING_PROFILES_ACTIVE=local
H2_DATABASE_URL=jdbc:h2:file:/tmp/skilltro;DB_CLOSE_ON_EXIT=FALSE
SPRING_H2_CONSOLE_ENABLED=false
SKILLTRO_SESSION_COOKIE_SAME_SITE=none
SKILLTRO_SESSION_COOKIE_SECURE=true
SKILLTRO_CORS_ALLOWED_ORIGINS=https://<your-vercel-project>.vercel.app
```

Replace the CORS value with the exact Vercel origin (no trailing slash). Render supplies `PORT`. Do not set `SPRING_PROFILES_ACTIVE=production`; this project currently has no production database profile.

Render's free service filesystem is ephemeral. The H2 database can be lost on restarts, redeploys, or idle spin-down; the synthetic demo seed is recreated at startup, but user-created changes are not guaranteed to persist. Keep real personal data out of this demo deployment.

## Verify locally

Run backend tests from `backend/`:

```powershell
.\mvnw.cmd clean test
```

Build the frontend from `frontend/`:

```powershell
npm ci
npm run build
```

## Key files

- `frontend/src/App.jsx` — React interface and API client.
- `frontend/vite.config.js` — local API proxy.
- `frontend/vercel.json` — Vercel single-page application fallback.
- `backend/src/main/java/org/skilltro/` — REST API, domain model, repositories, services, and seed data.
- `backend/src/main/resources/db/migration/` — Flyway schema migration.
- `backend/Dockerfile` — Render Docker build.
