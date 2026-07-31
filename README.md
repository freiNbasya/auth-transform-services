`auth-api` handles registration and login, then calls `data-api` to transform text and stores a record of
every processed request in Postgres. `data-api` performs the transform and only answers requests that carry
the shared internal token.

Both services share the Compose default network, so `auth-api` reaches Service B at `http://data-api:8081`.
Postgres is not published to the host: only `auth-api` needs it, and port 5432 is often already occupied.

## Endpoints

| Service    | Method | Path                 | Auth                     | Success  |
| ---------- | ------ | -------------------- | ------------------------ | -------- |
| `auth-api` | POST   | `/api/auth/register` | none                     | 201      |
| `auth-api` | POST   | `/api/auth/login`    | none                     | 200      |
| `auth-api` | POST   | `/api/process`       | `Authorization: Bearer`  | 200      |
| `data-api` | POST   | `/api/transform`     | `X-Internal-Token`       | 200      |

The transform reverses the input and uppercases it, so `hello` becomes `OLLEH`.

## Configuration

All configuration comes from environment variables. Compose falls back to development defaults, so
`docker compose up` works on a clean checkout with no setup. You can set up your own `.env`

| Variable            | Used by            | Notes                                                      |
| ------------------- | ------------------ | ---------------------------------------------------------- |
| `POSTGRES_URL`      | auth-api           | JDBC URL, set by Compose to the `postgres` service         |
| `POSTGRES_USER`     | auth-api, postgres |                                                            |
| `POSTGRES_PASSWORD` | auth-api, postgres |                                                            |
| `JWT_SECRET`        | auth-api           | HS256 signing key, **must be at least 32 bytes**           |
| `INTERNAL_TOKEN`    | auth-api, data-api | Shared secret for the `X-Internal-Token` header            |
| `DATA_API_URL`      | auth-api           | Defaults to `http://data-api:8081`                         |

Both services refuse to start if `JWT_SECRET` or `INTERNAL_TOKEN` is missing, rather than falling back to an
insecure default at runtime.

## Run

Requires JDK 21 and Maven 3.9+ for the build, and Docker for everything else.

```bash
mvn -f auth-api/pom.xml clean package -DskipTests
mvn -f data-api/pom.xml clean package -DskipTests
docker compose up -d --build
```

The Dockerfiles copy the jars produced by the two Maven commands, so **build the jars before**
`docker compose up`. If you would rather not install Maven locally, build in a container instead:

```bash
docker run --rm -v "$PWD:/workspace" -w /workspace maven:3.9-eclipse-temurin-21 \
  sh -c "mvn -f auth-api/pom.xml clean package -DskipTests && mvn -f data-api/pom.xml clean package -DskipTests"
```

`auth-api` waits for the Postgres healthcheck before starting, so the first `up` needs no retries. Flyway
creates the `users` and `processing_log` tables on startup; Hibernate is set to `validate` so the entities are
checked against the migration rather than modifying the schema.

Shut down with `docker compose down`, or `docker compose down -v` to also drop the database volume.

## Test

### bash

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"a@a.com","password":"pass"}'

TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"a@a.com","password":"pass"}' | sed -n 's/.*"token":"\([^"]*\)".*/\1/p')

curl -X POST http://localhost:8080/api/process \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"text":"hello"}'
# {"result":"OLLEH"}
```

### PowerShell

```powershell
curl.exe -X POST http://localhost:8080/api/auth/register -H "Content-Type: application/json" -d '{"email":"a@a.com","password":"pass"}'

$token = (curl.exe -s -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d '{"email":"a@a.com","password":"pass"}' | ConvertFrom-Json).token

curl.exe -X POST http://localhost:8080/api/process -H "Authorization: Bearer $token" -H "Content-Type: application/json" -d '{"text":"hello"}'
# {"result":"OLLEH"}
```

### Confirm the record was stored

```bash
docker compose exec postgres psql -U app -d appdb \
  -c "SELECT u.email, l.input_text, l.output_text, l.created_at FROM processing_log l JOIN users u ON u.id = l.user_id;"
```

### Confirm Service B rejects untrusted callers

```bash
curl -i -X POST http://localhost:8081/api/transform \
  -H "Content-Type: application/json" -d '{"text":"hello"}'
# 403, and the same with a wrong X-Internal-Token value
```

## Data model

`V1__init.sql` creates:

- **users**: `id` (UUID PK), `email` (unique index, stored lowercased), `password_hash` (BCrypt)
- **processing_log**: `id` (UUID PK), `user_id` (FK to `users.id`), `input_text`, `output_text`,
  `created_at` (`timestamptz`), an index on `(user_id, created_at DESC)`

## Error responses

Every error from both services uses one shape:

```json
{
  "timestamp": "2026-07-29T14:43:01.467782851Z",
  "status": 409,
  "error": "Conflict",
  "message": "Email is already registered"
}
```

| Status | When                                                                     |
| ------ | ------------------------------------------------------------------------ |
| 400    | Validation failure or malformed JSON                                     |
| 401    | Bad credentials on login; missing, expired, or invalid bearer token       |
| 403    | `data-api` called with a missing or invalid `X-Internal-Token`            |
| 409    | Registering an email that already exists                                 |
| 502    | `data-api` unreachable, slow, or returning an error                       |

`auth-api` applies a 2s connect and 5s read timeout to its call to `data-api`, so an unhealthy Service B
produces a prompt 502 instead of a hanging request. The log row is only written after a successful
transform, so failures leave no partial records.

## Notes on choices

- Login reveals nothing: An unknown address and a wrong password both return the same 401 body.
- Emails are normalised: trimmed, lowercased
- Passwords are capped at 72 bytes: because BCrypt ignores anything beyond that, no minimum length is enforced
- No secrets or tokens are logged: failures log the reason and the target URI only
- The remote call happens outside a transaction: so no database connection is held while waiting on
  Service B.
- The default in-memory Spring Security user is disabled since authentication comes only from the JWT
  filter.

