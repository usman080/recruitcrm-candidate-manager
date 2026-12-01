# AI-assisted development process

This project was built in two phases with an AI coding assistant. The implementation and test outcomes below describe the work completed in this repository; the manual review sections are intentionally left for the developer to complete before submission.

## Phase 1: initial prototype

The first phase turned the assignment into a small Java/Spring Boot service with candidate CRUD, composed search filters, page limits, an H2 persistence setup, error handling, integration tests, and initial design/run documentation. The supplied FocusMode project was inspected as a reference for using Gradle and Spring Boot with Java 17. The prototype was committed as `39b480f` and left unchanged.

## Phase 2: architectural review and production hardening

The production requirements were used as a review checklist. AI assistance helped map the H2 prototype to PostgreSQL/Flyway, identify migration-owned constraints and indexes, add soft deletion and optimistic locking, implement hashed rotating refresh sessions and token-family reuse detection, map roles to explicit authorities, and add request IDs, rate limits, Actuator, OpenAPI, Docker, and Postgres Testcontainers. The AI also drafted the updated architecture, security, and scaling documentation.

## How generated output was reviewed and changed

- Database schema ownership was moved to Flyway; Hibernate is configured only to validate the schema.
- The candidate model retained normalized skills and existing search behavior while adding status, audit references, soft-delete fields, generated search text, and an optimistic version.
- Public registration was constrained to the lowest-privilege role to prevent role self-assignment.
- Refresh tokens are random, stored only as hashes, rotated once, and locked during refresh. Reuse revokes the entire family in a committed transaction.
- Search sorting is mapped from a fixed allowlist. Rate-limit maps have expiry cleanup and a hard size bound; their single-instance scope is documented.
- Tests were moved from H2 to a real PostgreSQL 16 Testcontainers instance. The first real schema validation exposed a `CHAR`/`VARCHAR` mismatch in the refresh hash; the migration was corrected to match the entity mapping.
- An initial method-security denial surfaced as a generic 500. A dedicated handler was added so it returns the required 403 ProblemDetail.

## Validation performed

`./gradlew clean test` was run against PostgreSQL 16 using Testcontainers and completed successfully. The suite covers CRUD, multi-filter search, pagination, validation, duplicate email, version conflicts, soft delete, auth registration/login/refresh/reuse, session management, the role matrix, and both auth-IP and candidate-user rate limits. The Docker Compose and image build commands are documented for manual review.

## Recommendations not adopted

The original H2 prototype was replaced rather than extended with more local persistence. Production search is still backed by PostgreSQL trigram indexing instead of adding Elasticsearch/OpenSearch immediately; the design explains the CDC-based path if search complexity or volume justifies it. Rate limits use Bucket4j local buckets for this single-node runnable service; distributed Redis storage is identified as the multi-instance evolution. Access JWTs remain valid until their short 15 minute expiration after session logout; immediate revocation would require a denylist or token introspection and additional shared state.

## Manual review notes (complete before submission)

- **Code and security review:** [Add the areas you personally inspected and any changes you made.]
- **Local run and API review:** [Record Docker Compose, Swagger, and authenticated curl checks performed in your environment.]
- **Test review:** [Record the exact command and result you independently verified.]
- **Tradeoffs you would revisit:** [Add your own view on sessions, rate limiting, database/search choices, and scale.]
- **AI output you changed or rejected:** [Add any additional examples from your review.]
