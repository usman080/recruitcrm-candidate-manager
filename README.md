# RecruitCRM Candidate Manager

A Java 17 / Spring Boot 4 REST backend for candidate management. It uses PostgreSQL 16, Flyway migrations, normalized candidate skills, signed JWT access tokens, stateful rotating refresh sessions, method-level permissions, and configurable Bucket4j rate limits.

## Run with Docker Compose

Requirements: Docker Compose v2. Compose starts PostgreSQL, builds the application image, waits for the database health check, runs Flyway migrations, and seeds development accounts.

```sh
docker compose up --build
```

The API listens on `http://localhost:8080`. Swagger UI is at [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html); OpenAPI JSON is at `/v3/api-docs`. Health is available at `/actuator/health`; metrics require the `USER_MANAGE` permission at `/actuator/metrics`.

The compose defaults are for a local demo only. The seeded development accounts are:

| Role | Email | Default development password |
|---|---|---|
| Hiring manager | `manager@recruitcrm.local` | `DevPassword!123` |
| Recruiter | `recruiter@recruitcrm.local` | `DevPassword!123` |
| Admin | `admin@recruitcrm.local` | `DevPassword!123` |

Set `SEED_PASSWORD` to change the seeded account password before starting. Never use the development credentials or compose defaults in a deployed environment. Set a strong `JWT_SECRET` (at least 32 bytes), database credentials, and `SEED_DEV_USERS=false` in production; provide these values through a secret manager.

To start only PostgreSQL and run the application with Gradle:

```sh
docker compose up -d postgres
export DATABASE_URL=jdbc:postgresql://localhost:5432/candidate_manager
export DATABASE_USERNAME=candidate_manager
export DATABASE_PASSWORD=candidate_manager
export JWT_SECRET='replace-with-at-least-32-random-bytes'
export SEED_DEV_USERS=true
export SEED_PASSWORD='DevPassword!123'
./gradlew bootRun
```

Flyway creates and upgrades the schema. Hibernate is set to `ddl-auto=validate` and does not mutate production schema. To stop the stack, run `docker compose down`; add `-v` only when you intend to remove the local database volume.

## API overview

All routes are versioned under `/api/v1`. Candidate routes require a bearer access token.

| Method | Path | Permission | Behavior |
|---|---|---|---|
| `POST` | `/api/v1/auth/register` | Public | Creates a Hiring Manager account; clients cannot select their own role |
| `POST` | `/api/v1/auth/login` | Public | Returns a 15 minute access token and a 7 day refresh token |
| `POST` | `/api/v1/auth/refresh` | Public | Rotates a refresh token; a replay revokes its full token family |
| `POST` | `/api/v1/auth/logout` | Authenticated | Revokes the supplied refresh session owned by the current user |
| `POST` | `/api/v1/auth/logout-all` | Authenticated | Revokes all refresh sessions for the current user |
| `GET` | `/api/v1/auth/sessions` | Authenticated | Lists the current user's active sessions |
| `DELETE` | `/api/v1/auth/sessions/{sessionId}` | Authenticated | Revokes one of the current user's sessions |
| `POST` | `/api/v1/candidates` | `CANDIDATE_WRITE` | Create candidate |
| `GET` | `/api/v1/candidates/{id}` | `CANDIDATE_READ` | Read candidate |
| `GET` | `/api/v1/candidates` | `CANDIDATE_READ` | Search candidates |
| `PUT` | `/api/v1/candidates/{id}` | `CANDIDATE_WRITE` | Replace editable fields; include the current `version` |
| `DELETE` | `/api/v1/candidates/{id}` | `CANDIDATE_DELETE` | Soft delete; returns `204` |

Roles map to permissions as follows: `HIRING_MANAGER` can read, `RECRUITER` can read and write, and `ADMIN` can read, write, delete, and manage users. Public registration always grants the least-privileged Hiring Manager role. Development role accounts are seeded only when `SEED_DEV_USERS=true`.

Candidate request fields are `fullName`, `email`, `phone`, `currentTitle`, `company`, `location`, `yearsExperience`, `skills`, `availability`, and optional `status`. `status` accepts `NEW`, `IN_REVIEW`, `SHORTLISTED`, `REJECTED`, or `HIRED`; skills and email are normalized. An update must include the `version` returned by the previous read. Stale versions return `409 Conflict`. Search supports `query`, `location`, `company`, exact `skill`, `availability`, `status`, `minExperience`, `maxExperience`, `page`, `size`, `sort`, and `direction`. Sort fields are allowlisted (`fullName`, `createdAt`, `updatedAt`, `yearsExperience`, `location`, `status`); page size is 1–100.

Errors use RFC 7807 `ProblemDetail` JSON, with an `X-Request-Id` correlation value. Auth endpoints default to 10 requests per IP per minute; candidate endpoints default to 60 requests per authenticated user per minute. Limits can be disabled in tests with `security.rate-limit.enabled=false` or configured with the `AUTH_RATE_LIMIT_*` and `CANDIDATE_RATE_LIMIT_*` environment variables.

## Authenticated examples

Log in to obtain an access token:

```sh
curl -s http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"recruiter@recruitcrm.local","password":"DevPassword!123"}'
```

Create and search candidates using the returned `accessToken`:

```sh
curl -X POST http://localhost:8080/api/v1/candidates \
  -H 'Authorization: Bearer <accessToken>' -H 'Content-Type: application/json' \
  -d '{"fullName":"Asha Rao","email":"asha@example.com","phone":"+91-9000000000","currentTitle":"Backend Engineer","company":"Example Co","location":"Bengaluru","yearsExperience":6,"skills":["Java","Spring"],"availability":"2 weeks"}'

curl 'http://localhost:8080/api/v1/candidates?location=Bengaluru&skill=java&minExperience=5&status=NEW&size=10' \
  -H 'Authorization: Bearer <accessToken>'
```

On update, send the candidate's returned version in the JSON body. Refresh tokens should be stored in a protected client-side location and rotated on use; the server stores only their SHA-256 hashes.

## Tests

The integration suite uses PostgreSQL 16 Testcontainers and MockMvc. It tests schema migrations and Hibernate validation against PostgreSQL rather than an embedded database.

```sh
./gradlew clean test
```

Docker must be running and reachable by the test process. Coverage includes CRUD, filtering, pagination, validation, duplicate emails, soft deletion, optimistic locking, refresh rotation/reuse detection, sessions, RBAC, and rate limiting.

## Design notes

- [Technical design, data model, and scaling plan](docs/DESIGN.md)
- [AI-assisted development process and review notes](docs/AI_USAGE.md)
