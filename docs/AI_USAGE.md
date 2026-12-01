# AI-Assisted Development Process

This project was built in two phases using an AI coding assistant (Codex) guided by explicit architectural specifications and manual verification.

## 1. Where AI Was Used

- **Phase 1 (Initial Prototype):** Scaffolding the Java 17 / Spring Boot project with Gradle Kotlin DSL (`build.gradle.kts`), candidate CRUD endpoints, JPA Specifications for multi-criteria filtering, pagination, input validation, and an initial H2-backed integration test suite (committed as `39b480f`).
- **Phase 2 (Production Hardening):** Refactoring the prototype to PostgreSQL 16 + Flyway migrations, adding soft deletion and `@Version` optimistic locking, implementing stateless JWT access tokens with stateful rotating refresh sessions and token-family reuse detection, wiring method-level RBAC permissions, adding Bucket4j rate limiting, correlation IDs (`X-Request-Id`), Spring Boot Actuator, OpenAPI/Swagger, Docker Compose, and Testcontainers integration tests.
- **Documentation:** Drafting the initial structure of `README.md` and `docs/DESIGN.md`, including the Mermaid ER and sequence diagrams.

## 2. How AI Was Used

Rather than asking for a single monolithic generation, I used an iterative, spec-driven workflow:
1. Generated a minimal working baseline first (`39b480f`) to validate core candidate CRUD and filtering behavior.
2. Reviewed the baseline against production engineering requirements (persistence, schema ownership, authentication/session security, rate limiting, and observability) and authored a structured upgrade specification.
3. Directed the AI to apply the upgrade incrementally while preserving clean layering (Controller -> Service -> Repository, separated request/response records) and verifying every change against automated tests.

## 3. How Output Was Validated

- **Automated Test Suite:** Ran `./gradlew clean test` locally against a real PostgreSQL 16 Testcontainers instance (`BUILD SUCCESSFUL in 13s`, 5/5 tasks executed). The suite validates Flyway migrations, Hibernate `ddl-auto=validate`, CRUD, multi-criteria filtering, pagination, input validation, duplicate email conflicts, optimistic locking (`409 Conflict`), soft deletion (`404` on subsequent reads), auth registration/login/refresh/reuse-detection, session management, RBAC role matrix (`403` enforcement), and both per-IP auth and per-user candidate rate limits (`429`).
- **Container & Runtime Check:** Verified the multi-stage `Dockerfile` and `docker-compose.yml` locally using `docker compose up --build -d` (PostgreSQL health check passed and application container started cleanly) followed by `docker compose down -v`.
- **Manual Code & Doc Review:** Inspected the Flyway SQL migrations, Spring Security configuration, exception handling (`ProblemDetail`), and documentation to ensure consistency across Java 17, Gradle, Docker, and API contracts.

## 4. Changes Made to AI-Generated Output

- **Schema Ownership & Type Alignment:** Moved schema creation fully to Flyway with Hibernate set strictly to `validate`. Running tests against real PostgreSQL 16 caught a `CHAR`/`VARCHAR` type mismatch on the refresh token hash column that H2 had masked; the migration was corrected to match the JPA mapping.
- **Security Error Handling:** An initial method-security (`@PreAuthorize`) denial surfaced as a generic `500 Internal Server Error`. Added a dedicated exception handler in `@RestControllerAdvice` so authorization failures return a consistent `403 Forbidden` RFC 7807 `ProblemDetail`.
- **Privilege Escalation Prevention:** Constrained `POST /api/v1/auth/register` to always assign the lowest-privilege role (`HIRING_MANAGER`) so callers cannot self-assign elevated roles.
- **Session Locking & Reuse Detection:** Ensured refresh tokens are stored only as SHA-256 hashes, locked the owning user row before session rotation to serialize concurrent refresh/logout operations, and revoked the entire `token_family_id` when a revoked token is replayed.
- **Query & Rate-Limit Hardening:** Restricted candidate search sorting to an explicit allowlist to prevent invalid sort property injection, and added expiry cleanup plus a size bound to the in-memory Bucket4j map.
- **Documentation Cleanup:** Removed unrelated local reference notes that the AI had included in its initial draft and aligned all docs with the verified runtime setup.

## 5. Recommendations Not Adopted (and Why)

- **Keeping H2 for Local/Test Persistence:** The initial prototype used H2. I rejected extending H2 because it hides PostgreSQL-specific behavior (such as `pg_trgm` GIN indexes, partial unique indexes on `lower(email) WHERE deleted = false`, and strict column type validation). Moving to PostgreSQL 16 + Testcontainers gave realistic test confidence.
- **Adding Elasticsearch/OpenSearch Immediately:** While a dedicated search engine is ideal at massive scale, introducing it now would add unnecessary operational complexity for a moderate dataset. I kept PostgreSQL `pg_trgm` trigram search for the current scope and documented the transactional outbox + CDC migration path in `docs/DESIGN.md`.
- **Distributed Redis Rate Limiting & JWT Denylisting:** For a single-node runnable assignment, local Bucket4j buckets and short-lived (15-minute) stateless JWTs avoid extra infrastructure dependencies. Moving bucket state to Redis and introducing token introspection/denylisting are documented as the multi-instance scaling steps.