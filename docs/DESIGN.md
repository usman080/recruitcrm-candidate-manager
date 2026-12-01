# Technical design

## Structure

The application uses Spring Boot MVC, Spring Data JPA, Jakarta Bean Validation, and an H2 file database. HTTP concerns live in `CandidateController` and `ApiExceptionHandler`; `CandidateService` owns the use cases and transaction boundaries; `CandidateRepository` and `CandidateSpecifications` handle storage and composable filters. `CandidateRequest` validates input, while `CandidateResponse` prevents persistence entities and lazy relationships from becoming the public API contract.

Candidate IDs are UUIDs. Email is normalized to lower case and unique, experience is a nonnegative integer, and skills are stored as a separate collection with a lookup index. Candidate rows have indexes for email, location, and experience. Search combines optional filters and returns deterministic, bounded pages.

H2 uses a local file by default for a zero-setup run. Hibernate updates the schema for this small assignment. Production deployment should use reviewed schema migrations (such as Flyway), managed PostgreSQL, TLS, secret management, authentication, authorization, request rate limits, and audit logging. The API intentionally has no authentication because identity and access rules are outside the assignment scope; it should not be exposed to an untrusted network as-is.

## Growth plan

For substantially more users and records, keep the stateless HTTP/service boundary and move to a managed PostgreSQL cluster. Add Flyway migrations, connection pooling, backups and point-in-time recovery. Use database constraints for uniqueness, indexes chosen from measured query plans, and cursor/keyset pagination for deep result sets. Search over large candidate collections can move to PostgreSQL full-text/trigram search or a dedicated search index, with the database remaining the source of truth and an outbox/CDC pipeline updating the index.

Scale application instances horizontally behind a load balancer, keep uploaded resumes in object storage rather than database rows, and use asynchronous jobs for parsing and bulk imports. Add authentication and role-based access, tenant scoping where needed, structured logs with correlation IDs, metrics, traces, and alerts. Load tests and production query metrics should guide partitioning or read replicas only if simpler indexing and query improvements no longer meet latency targets. Candidate personal data requires retention controls, least-privilege access, encryption in transit and at rest, and auditable deletion.

## Tradeoffs

This implementation favors a clear, runnable vertical slice and no external database setup. File-based H2 is suitable for local/demo use, not concurrent multi-instance production. Search uses case-insensitive substring matching for usability; unanchored substring matching can be expensive at scale, which is why the growth plan replaces it with indexed text search. Offset pagination is simple for a bounded assignment dataset; keyset pagination is a later step when deep pages become expensive.
