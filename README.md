# SecureID

Identity document registry. Java 21, Spring Boot 4.2.1, PostgreSQL, Flyway. Fake data only.

## Run locally

```powershell
docker compose up -d
$env:JAVA_HOME = 'C:\path\to\jdk-21'
mvn spring-boot:run
```

- Postgres listens on host port **5433** (see `docker-compose.yml`).
- App listens on 8080. If that port is busy: `$env:PORT = '8081'` first, and use that port below.
- Swagger UI: http://localhost:8080/swagger-ui.html
- Config via env vars: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `PORT`.
  For Neon: `DB_URL=jdbc:postgresql://<host>/<db>?sslmode=require`.

## Tests

```powershell
mvn test
```

The integration test starts its own Postgres with Testcontainers and is skipped if Docker is not running.

## curl cheat sheet (PowerShell: use `curl.exe`, not `curl`)

Request bodies live in `requests/`. Run from the project folder.

```powershell
curl.exe -X POST http://localhost:8080/api/citizens -H "Content-Type: application/json" -d "@requests/register-citizen.json"
curl.exe http://localhost:8080/api/citizens/1
curl.exe -X POST http://localhost:8080/api/citizens/1/documents -H "Content-Type: application/json" -d "@requests/issue-passport.json"
curl.exe http://localhost:8080/api/documents/PP1234567/verify
curl.exe -X POST http://localhost:8080/api/documents/PP1234567/revoke
```

Error cases: `requests/register-citizen-invalid.json` (400 field errors), `requests/issue-bad-format.json` (400),
`requests/issue-expired.json` (422). Repeating a request gives 409. Unknown ids give 404.

## Audit log

```powershell
docker exec secureid-postgres psql -U secureid -d secureid -c "select * from audit_log order by id"
```
