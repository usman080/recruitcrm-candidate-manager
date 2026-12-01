# Candidate Manager

A Java 17 REST API for managing recruiter candidate records. It supports create, read, full update, delete, free text search, combined filters, pagination, validation, and persistent storage.

## Run

Requirements: JDK 17 or newer. No separately installed Gradle or database is required; the Gradle wrapper is included and the default H2 database is stored under `./data/`.

```sh
./gradlew bootRun
```

The service listens on `http://localhost:8080`. Set `PORT` to change the port. To use a different JDBC database, set `DATABASE_URL`, `DATABASE_USERNAME`, and `DATABASE_PASSWORD` and provide the matching JDBC driver on the runtime classpath. The default H2 file survives application restarts.

## API

All endpoints are under `/api/v1/candidates` and use JSON. Candidate fields: `fullName`, `email`, `phone`, `currentTitle`, `company`, `location`, `yearsExperience`, `skills` (array), and `availability`. Email is case-insensitively unique; skills are normalized to lower case. `PUT` replaces the editable fields.

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/v1/candidates` | Create a candidate; returns `201` |
| `GET` | `/api/v1/candidates/{id}` | Get a candidate by UUID |
| `PUT` | `/api/v1/candidates/{id}` | Replace a candidate |
| `DELETE` | `/api/v1/candidates/{id}` | Delete; returns `204` |
| `GET` | `/api/v1/candidates` | Search and filter; returns a page |

Search query parameters can be combined: `query` (substring over name, email, title, company, location, skills), `location`, `company`, `skill` (exact match), `minExperience`, `maxExperience`, and `availability`. Pagination uses `page` (zero based) and `size` (1–100, default 20). Results are sorted by name. Invalid input returns `400`, missing records `404`, and duplicate email `409`, in a consistent error envelope.

Example:

```sh
curl -X POST http://localhost:8080/api/v1/candidates \
  -H 'Content-Type: application/json' \
  -d '{"fullName":"Asha Rao","email":"asha@example.com","phone":"+91-9000000000","currentTitle":"Backend Engineer","company":"Example Co","location":"Bengaluru","yearsExperience":6,"skills":["Java","Spring"],"availability":"2 weeks"}'

curl 'http://localhost:8080/api/v1/candidates?location=Bengaluru&skill=java&minExperience=5&size=10'
```

## Automated tests

```sh
./gradlew test
```

The integration suite exercises HTTP CRUD, multi-criteria filtering, pagination, validation, duplicate handling, and missing records against an isolated in-memory database.

## Design and AI notes

- [Technical design and growth plan](docs/DESIGN.md)
- [AI-assisted development process](docs/AI_USAGE.md)
