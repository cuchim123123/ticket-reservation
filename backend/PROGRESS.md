# Backend verification record

## Architecture audit

Identity, Planning and Participation now expose individual command and query records and execute handlers. Module composition roots wire the handlers. Application records define query projections, including separate public and organizer speaker types. Event and session reports, programme speakers, and registration history use bounded SQL round trips. The query-count regression runs against PostgreSQL.

The audit exercised PostgreSQL 17.12 with Compose and Testcontainers, 50 backend tests, four integrated browser scenarios and 149 responses across all 62 API operations. The earlier load measurements below describe the original implementation.

## Original P0–P8 baseline

1 December 2026. All 20 Must requirements, FR-16 and FR-22 are implemented. FR-21 is deferred.

| Milestone | Result |
|---|---|
| P0 | Java 21 build, Maven wrapper, PostgreSQL/Flyway V1–V8, runtime grants, CI definition and architecture checks |
| P1 | Account management, BCrypt, cookie sessions, CSRF, current-role authorization and permanent session revocation |
| P2 | Venues, rooms, speakers, owned drafts, sessions and atomic staff replacement |
| P3 | Cross-event room/speaker scheduling, publication, first-public session rules and guarded lifecycle |
| P4 | Event registration, reserved-session admission, history, owner cancellations and atomic cascades |
| P5 | Assigned staff desks, immutable attendance, repeated check-in and exact reports |
| P6 | Existing frontend integrated through HTTP, strict request validation and scoped projections |
| P7 | Independent bookmarks, derived agenda, synchronous notifications and first-read preservation |
| P8 | Local regression, real PostgreSQL races/rollback, restart, live contract, browser, production-build and load checks passed |

## Executed checks

- Java 21.0.13.1, Maven 3.9.11, Spring Boot 3.5.16, Flyway 11.20.3, PostgreSQL JDBC 42.7.11 and native PostgreSQL 18.1.
- Maven verify with ECMS_TEST_DATABASE_URL targeting the isolated ecms_test database passed 46 tests, with zero failures/errors/skips. Includes 32 PostgreSQL integration cases, 9 domain/value tests and 5 ArchUnit checks.
- Real transactions cover competing final places, personal overlap, cross-owner room/speaker races, capacity reduction races, cancellation vs admission/check-in, serialized last-admin changes, failed notice/cascade rollback, timestamp precision and the clock after a lock wait.
- Runtime database permissions reject attendance UPDATE and DELETE. Domain reconstruction retains history and validates structural state.
- PostgreSQL and application restarts preserved event IDs, participation history, immutable attendance timestamps and report values. backend/scripts/restart-snapshot.cjs performed the comparison.
- Frontend typecheck, lint, 20 unit/transport tests and HTTP production build passed. Built assets exclude mock fixture credentials/storage. The built frontend signed into the real backend without page errors.
- Four integrated Playwright tests passed in 30.6 seconds. Cover every API operation, organizer create/edit, staff desk, administrator edit, mobile personal views, current-role refresh, deactivation/reactivation, CSRF, scopes and public privacy.
- backend/scripts/validate-http.py accepted 149 captured live responses covering all 62 OpenAPI operations.

## Local performance

Twenty users, 60-second warmup and 300-second measured interval. Generated fixture adds 20 events, 200 sessions and 2,000 confirmed registrations to the demo dataset. Workload mixes browse, agenda, owner workspace/report, participant lists, registration and cancellation.

30,556 measured responses, zero request failures. Per-operation p95 ranged from 16.51 ms to 37.44 ms. The highest was participant search. Hardware was an AMD Ryzen 7 5800H, 16 logical CPUs and approximately 15 GiB RAM, Windows, local PostgreSQL. These are local measurements.

The measured/running artifact SHA-256 is 36BC7A002D8121D6705A62436A4FC10C6B60D623994291171D76CED5DA422239. Scripts and detailed results are in backend/scripts and backend/target/performance-results.json.

## Material decisions and limitations

Spring Boot 3.5.16 was selected after Java 21 compatibility and compilation checks. The proposed 4.2 pin remains design history. Flyway 11.20.3 supports the available PostgreSQL 18 server.

Docker Desktop could not start and its failed backend exhausted host memory. Graceful shutdown timed out, so its verified Desktop/backend processes were stopped. The isolated PostgreSQL cluster runs independently under .local/postgres on port 55432. Subsequent verification passed with bounded JVM heaps.

The Testcontainers execution path and Docker/CI launch remain unverified on this host. The same database test suite ran against native PostgreSQL 18.1. CI is configured to use Testcontainers when Docker is available.

HTTP is the frontend default. The earlier simulation is explicitly available through npm run dev:mock. Demo profile uses a fixed 2026-12-01T03:10:00Z clock and seeds an empty database only. Existing diagrams are preserved for the dedicated documentation phase.
