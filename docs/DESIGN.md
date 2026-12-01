# Technical design

## Runtime architecture

The service is a stateless Spring MVC application. Controllers define the HTTP contract, services own transaction boundaries and business rules, repositories isolate JPA access, and Flyway owns schema evolution. Request records are validated at the HTTP boundary; response records keep entity and lazy-collection details out of JSON. Candidate search is assembled from optional Criteria predicates and uses deterministic, paginated ordering.

### Data model

```mermaid
erDiagram
    USERS ||--o{ USER_SESSIONS : owns
    USERS ||--o{ CANDIDATES : creates
    USERS ||--o{ CANDIDATES : updates
    CANDIDATES ||--o{ CANDIDATE_SKILLS : has

    USERS {
        uuid id PK
        varchar email UK
        varchar password_hash
        varchar role
        boolean enabled
        timestamptz created_at
    }
    USER_SESSIONS {
        uuid id PK
        uuid user_id FK
        varchar token_hash UK
        uuid token_family_id
        varchar device_info
        varchar ip_address
        boolean revoked
        timestamptz expires_at
        timestamptz last_used_at
    }
    CANDIDATES {
        uuid id PK
        varchar full_name
        varchar email
        varchar status
        varchar location
        integer years_of_experience
        bigint version
        boolean deleted
        timestamptz deleted_at
        timestamptz created_at
        timestamptz updated_at
        uuid created_by FK
        uuid updated_by FK
        text search_text
    }
    CANDIDATE_SKILLS {
        uuid candidate_id FK
        varchar skill
    }
```

Candidate soft delete sets `deleted` and `deleted_at`; an ORM restriction excludes deleted candidates from normal reads. A partial unique index on `lower(email)` applies only to live rows so an address can be reused after deletion. Candidate updates require the response `version` and use JPA `@Version`; stale preconditions and concurrent writes both map to `409 Conflict`. Audit references point at the acting user.

Flyway V1 creates tables, constraints, the `pg_trgm` extension, and indexes. Hibernate runs in `validate` mode only. Candidate skills are normalized into a child table with a `(candidate_id, skill)` primary key and a skill lookup index.

### Index strategy

- B-tree indexes cover candidate `status`, `location`, `years_of_experience`, and `created_at`; live-record partial indexes keep deleted rows out of common filter scans.
- A partial unique B-tree index enforces live email uniqueness independent of case.
- The stored generated `search_text` combines normalized name, email, title, company, and location. A `pg_trgm` GIN index supports substring matching; a separate B-tree supports exact/ordered filters.
- Session indexes cover user lookup, token family revocation, and expiration cleanup. The opaque refresh-token hash is unique and indexed.
- Index changes should be justified against production query plans and cardinality; each additional index adds write and storage cost.

## Authentication and session lifecycle

Access JWTs are signed with HS256 and expire after 15 minutes. They contain a user ID, email subject, role, and explicit permissions. Spring Security's resource-server support validates bearer JWTs; method security checks individual candidate permissions. The signing secret is mandatory configuration and must come from a secret manager in deployed environments.

Refresh tokens are generated from cryptographically secure random bytes. Only their SHA-256 hashes are persisted. Each session records its user, family UUID, device/user-agent, IP, expiry, revocation, and last use. Session-changing operations lock the owning user first, then the session, to serialize refresh and logout-all across that user's tokens. On refresh the presented session is revoked, and a replacement token in the same family is created. If an already revoked token is presented, every session in that family is revoked. Logout revokes one owned session; logout-all revokes all of the user's sessions. Expired session rows are pruned after a 30-day retention window by a scheduled cleanup. Access JWTs remain valid until their short expiry, even after refresh-session revocation.

```mermaid
sequenceDiagram
    participant Client
    participant API
    participant DB
    Client->>API: login(email, password)
    API->>DB: verify password & insert hashed refresh session
    API-->>Client: access JWT (15m) + refresh token (7d)
    Client->>API: refresh(token A)
    API->>DB: lock A, revoke A & insert token B in family F
    API-->>Client: new access JWT + token B
    Client->>API: replay token A
    API->>DB: detect revoked A & revoke all sessions in F
    API-->>Client: 401 ProblemDetail
```

Public registration always assigns `HIRING_MANAGER`; clients cannot submit a role. Dev users are seeded only when explicitly enabled. Permission mapping is `HIRING_MANAGER` → read, `RECRUITER` → read/write, and `ADMIN` → read/write/delete/user-manage.

## Rate limiting and request operations

Bucket4j token buckets run after bearer authentication. Authentication routes key limits by remote IP; candidate routes key limits by authenticated user UUID. A bounded in-process map avoids unbounded key retention and reports remaining tokens plus `Retry-After` with a ProblemDetail on 429. This protects a single application instance. Behind a load balancer, use a trusted proxy configuration for client IPs; do not accept arbitrary forwarded headers. Multi-instance enforcement should move bucket state to Redis (Bucket4j distributed integration) or an API gateway.

The request-ID filter validates or generates `X-Request-Id`, echoes it, and stores it in MDC for logs and ProblemDetail responses. Actuator exposes health probes and metrics; health detail is hidden. Graceful shutdown allows requests to finish before process exit. OpenAPI documents the bearer scheme and Swagger UI is publicly reachable in this demo; restrict documentation access if the deployment requires it.

## Security and deployment considerations

Passwords are BCrypt-hashed and checked with a dummy hash for unknown accounts to reduce timing-based account enumeration. Login and registration are rate-limited. Access tokens are not persisted; refreshing/logout does not invalidate an already-issued access token before its 15 minute expiry. Database URLs, passwords, JWT keys, and seed passwords are environment-driven. Compose defaults are strictly for local development. The service has no tenant model; add tenant scoping before serving multiple recruiting organizations from one database.

The multi-stage Docker image builds with JDK 17, runs on the smaller JRE image, and drops root privileges. PostgreSQL is the source of truth. Use a managed database, encrypted transport, managed credentials, backups, and a tested recovery procedure for production.

## Scaling and evolution

1. **Application and database scaling:** Keep the application stateless, place multiple replicas behind a load balancer, and move session/rate-limit shared state to Redis or another managed store. Use a connection pool sized against the database's total connection budget. Add read replicas for read-heavy workloads after measuring replica lag and query demand. Route writes and immediately consistent reads to the primary where required.
2. **Large tables:** Use keyset pagination for deep browsing and keep filter indexes aligned with real query plans. Partition candidates by tenant or a measured time/key dimension only when table size and maintenance windows justify it. Keep migrations backward-compatible for rolling deploys, and build large indexes concurrently where supported.
3. **Search:** PostgreSQL trigram search is adequate for a moderate candidate store. If fuzzy, multilingual, faceted, or high-volume search outgrows it, publish candidate changes through a transactional outbox and CDC to Elasticsearch/OpenSearch. Keep Postgres authoritative, make indexing idempotent, and expose eventual-consistency semantics for search results.
4. **Files and asynchronous work:** Store resumes in encrypted object storage and persist metadata/permissions in Postgres. Parse, enrich, import, and index documents through queued workers with retries and dead-letter handling. Avoid long-running work inside API transactions.
5. **Security, operations, and privacy:** Add tenant-level isolation, fine-grained audit events, retention/deletion workflows, key rotation, token/session anomaly monitoring, and backup restore drills. Export metrics and traces to an observability backend and alert on latency, error rate, pool saturation, database health, queue lag, refresh-token reuse, and rate-limit pressure.
6. **Testing and capacity:** Add load tests using realistic candidate/skill distributions and concurrency. Track p95/p99 latency and database plans before adding replicas, partitions, or a search cluster. Use rolling schema changes and verify both old and new application versions during migration windows.

The current HMAC key is a single shared signing secret. At larger scale, asymmetric signing with key IDs and staged key rotation can reduce distribution risk. The local Bucket4j map is per-process; a shared Redis backend is needed for consistent limits across instances.
