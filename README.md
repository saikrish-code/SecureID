# SecureID

Identity document registry. Java 21, Spring Boot 4.2.1, PostgreSQL (Neon in production), Flyway, Spring Security with JWT.
Runs as a container on Vercel. Fake data only.

## Configuration (environment variables)

| Name | Needed | Meaning |
|---|---|---|
| `PGHOST` | yes | Database host. On Neon: the **pooled** host (`...-pooler...`). Used by the app. |
| `PGHOST_UNPOOLED` | on Neon | The **direct** host. Flyway migrations use it. If unset, Flyway uses `PGHOST`. |
| `PGDATABASE`, `PGUSER`, `PGPASSWORD` | yes | Database name and login. No defaults. |
| `PGPORT` | no | Default 5432. |
| `PGSSLMODE` | no | Default **`require`**. Only local development sets `disable`. |
| `JWT_SECRET` | yes | At least 32 random characters. The app will not start without it. |
| `JWT_TTL` | no | Token lifetime, default `15m`. |
| `SECUREID_ADMIN_USERNAME`, `SECUREID_ADMIN_PASSWORD` | first start | Creates the first ADMIN if none exists. Remove the password afterwards. |
| `PORT` | no | Default **80** (what Vercel expects). |
| `SWAGGER_ENABLED` | no | Default `true`. Set `false` in production. |
| `DB_POOL_SIZE` | no | Connections per instance, default 5. |

`GET /health` is public and returns `{"status":"UP"}`. It does not touch the database.

## Local development

1. Copy `.env.example` to `.env` (git-ignored) and replace every placeholder with your own random value.
2. Start Postgres: `docker compose up -d` (host port **5433**).
3. Run the app with Maven (Java 21):

```powershell
$env:JAVA_HOME = 'C:\path\to\jdk-21'
mvn spring-boot:run
```

Spring Boot reads `.env` itself. The app listens on `PORT` from `.env` (8080 in the example).
Swagger UI: `/swagger-ui.html`. Log in at `/api/auth/login`, click **Authorize**, paste the token.

### Run the Vercel image locally

```powershell
docker compose --profile container up -d --build
```

This builds `Dockerfile.vercel`, starts the app on http://localhost:8082 (container port 80) with `PGSSLMODE=disable`
(local Postgres has no TLS), and gives Flyway a different host than the app, like Neon's pooled/direct hosts.
Stop and reset everything: `docker compose --profile container down -v`.

## Deploy to Vercel

1. Push the repo. The project root has `Dockerfile.vercel`, so Vercel uses the Container preset.
2. Add the Neon integration (or paste its values): it provides `PGHOST`, `PGHOST_UNPOOLED`, `PGDATABASE`, `PGUSER`, `PGPASSWORD`.
3. Add `JWT_SECRET`, `SECUREID_ADMIN_USERNAME`, `SECUREID_ADMIN_PASSWORD`, and `SWAGGER_ENABLED=false`.
4. Do **not** set `PGSSLMODE` (default is `require`) or `PORT` (default is 80).
5. After the first deploy, remove `SECUREID_ADMIN_PASSWORD` and redeploy.

The container runs as a non-root user. If Vercel refuses to bind port 80 for a non-root user, set `PORT=8080` in the project settings.
The image build skips tests (they need Docker), so run `mvn test` in CI before deploying.

Notes: the app has no state between requests, so instances can scale to zero and back. The first request after idle can be slow
because the container and the Neon database both wake up. Startup is shortened with a class-data archive built into the image,
the C1 JIT only, and the serial GC (override with `JAVA_OPTS`).

## Who can do what

| Endpoint | Roles |
|---|---|
| `GET /health`, `POST /api/auth/login` | anyone |
| `POST /api/citizens`, `GET /api/citizens/{id}` | OFFICER, ADMIN |
| `POST /api/citizens/{id}/documents`, `GET /api/documents/{number}/verify` | OFFICER, ADMIN |
| `POST /api/documents/{number}/revoke` | ADMIN |
| `POST /api/staff`, `GET /api/audit-logs` | ADMIN |

No token or a bad/expired token gives 401. A valid token with the wrong role gives 403.

## Tests

```powershell
mvn test
```

Integration tests start their own Postgres with Testcontainers (skipped if Docker is not running). Their secrets are random per run.

## curl cheat sheet (PowerShell: use `curl.exe`; replace the port with yours)

```powershell
$login = curl.exe -s -X POST http://localhost:8082/api/auth/login -H "Content-Type: application/json" -d "{\"username\":\"admin\",\"password\":\"YOUR_ADMIN_PASSWORD\"}"
$token = ($login | ConvertFrom-Json).accessToken
curl.exe -X POST http://localhost:8082/api/citizens -H "Content-Type: application/json" -H "Authorization: Bearer $token" -d "@requests/register-citizen.json"
curl.exe -X POST http://localhost:8082/api/citizens/1/documents -H "Content-Type: application/json" -H "Authorization: Bearer $token" -d "@requests/issue-passport.json"
curl.exe -H "Authorization: Bearer $token" http://localhost:8082/api/documents/PP1234567/verify
curl.exe -X POST -H "Authorization: Bearer $token" http://localhost:8082/api/documents/PP1234567/revoke
curl.exe -H "Authorization: Bearer $token" "http://localhost:8082/api/audit-logs?page=0&size=20"
```

Request bodies are in `requests/`.
