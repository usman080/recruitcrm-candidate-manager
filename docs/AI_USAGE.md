# AI-assisted development process

## Where and how AI was used

An AI coding assistant was used during project setup and implementation to turn the assignment requirements into a small Java/Spring Boot REST API, propose the package boundaries and candidate data model, draft CRUD/search/filter behavior, and prepare the run, design, and AI usage documentation. The assistant also reviewed likely edge cases such as duplicate email, malformed input, pagination bounds, missing IDs, and how the project could evolve as record counts grow.

## Validation

The generated implementation is validated by the included HTTP integration tests. They use an isolated in-memory H2 database and cover CRUD, several simultaneous filters, pagination, validation errors, duplicate emails, and missing records. Run them with `./gradlew test`. The application can be run locally with `./gradlew bootRun` and exercised with the curl examples in the README.

## Human review and changes

The initial design was adjusted to use request/response records rather than exposing persistence entities, to normalize email and skills at the boundary, to make email uniqueness a database constraint as well as a service check, to return consistent error responses, and to cap page size. The search criteria are composed in one specification so filters can be added without creating a separate repository method for each combination. Documentation makes the H2 single-instance limitation explicit.

## Recommendations not adopted

The AI initially considered a dependency-free HTTP server and custom JSON parsing. That was not used because hand-written JSON parsing would add maintenance and security risk. A familiar Spring MVC/JPA stack, consistent with the supplied FocusMode reference project, provides established HTTP, validation, persistence, and test support. The AI also suggested moving immediately to a production database and search service; that was deferred because the assignment asks for a runnable small application and a documented growth path, not an operational production deployment.

The developer should review and understand the implementation and re-run the documented commands in the target environment before submission.
