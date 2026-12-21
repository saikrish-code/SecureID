# SecureID

Identity document registry. Java 21, Spring Boot 4.2.1, PostgreSQL, Flyway, Spring Security with JWT. Fake data only.

## First-time setup

1. Copy `.env.example` to `.env` (it is git-ignored) and replace every placeholder with your own random value.
   - `DB_PASSWORD`: any long random string.
   - `JWT_SECRET`: random, at least 32 characters. The app refuses to start without it.
   - `SECUREID_ADMIN_USERNAME` / `SECUREID_ADMIN_PASSWORD`: the first ADMIN (password 12 to 72 ASCII characters).
2. Start the database and the app:

```powershell
docker compose up -d
$env:JAVA_HOME = 'C:\path\to\jdk-21'
mvn spring-boot:run
```

- `.env` is read by both docker compose and Spring Boot. In production the same names are real environment variables.
- Postgres listens on host port **5433**. The app listens on 8080 (`$env:PORT = '8081'` to change).
- The first ADMIN is created only when no ADMIN exists. After that, remove `SECUREID_ADMIN_PASSWORD` from the environment.
- Swagger UI: http://localhost:8080/swagger-ui.html. Log in via `/api/auth/login`, then click **Authorize** and paste the token.
  Set `SWAGGER_ENABLED=false` in production.

## Who can do what

| Endpoint | Roles |
|---|---|
| `POST /api/auth/login` | anyone |
| `POST /api/citizens`, `GET /api/citizens/{id}` | OFFICER, ADMIN |
| `POST /api/citizens/{id}/documents`, `GET /api/documents/{number}/verify` | OFFICER, ADMIN |
| `POST /api/documents/{number}/revoke` | ADMIN |
| `POST /api/staff`, `GET /api/audit-logs` | ADMIN |

No token or a bad/expired token gives 401. A valid token with the wrong role gives 403. Tokens last 15 minutes (`JWT_TTL`).

## Tests

```powershell
mvn test
```

Integration tests start their own Postgres with Testcontainers (skipped if Docker is not running). All secrets in tests are random per run.

## curl cheat sheet (PowerShell: use `curl.exe`, not `curl`)

Log in and keep the token in a variable:

```powershell
$login = curl.exe -s -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d "{\"username\":\"admin\",\"password\":\"YOUR_ADMIN_PASSWORD\"}"
$token = ($login | ConvertFrom-Json).accessToken
```

Then send it on every other call:

```powershell
curl.exe -X POST http://localhost:8080/api/staff -H "Content-Type: application/json" -H "Authorization: Bearer $token" -d "@requests/create-officer.json"
curl.exe -X POST http://localhost:8080/api/citizens -H "Content-Type: application/json" -H "Authorization: Bearer $token" -d "@requests/register-citizen.json"
curl.exe -H "Authorization: Bearer $token" http://localhost:8080/api/citizens/1
curl.exe -X POST http://localhost:8080/api/citizens/1/documents -H "Content-Type: application/json" -H "Authorization: Bearer $token" -d "@requests/issue-passport.json"
curl.exe -H "Authorization: Bearer $token" http://localhost:8080/api/documents/PP1234567/verify
curl.exe -X POST -H "Authorization: Bearer $token" http://localhost:8080/api/documents/PP1234567/revoke
curl.exe -H "Authorization: Bearer $token" "http://localhost:8080/api/audit-logs?page=0&size=20"
```

Request bodies live in `requests/`. Error samples: `register-citizen-invalid.json` (400), `issue-bad-format.json` (400),
`issue-expired.json` (422). Repeating a request gives 409, unknown ids give 404.
