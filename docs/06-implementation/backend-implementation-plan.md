# ECMS backend implementation plan

**Ready for P0 engineering · Java 21 · Spring Boot · PostgreSQL**

Build under `backend/` as one modular monolith with three business modules. Deliver the 20 Must requirements, FR-16 Personal Agenda and FR-22 In-app Notifications. FR-21 Waiting List remains deferred.

## Decisions the implementation depends on

| Concern | Implementation contract |
|---|---|
| Ownership | Identity owns accounts and current authority. Planning owns the event, programme, resources and staff assignments. Participation owns admissions, attendance, bookmarks and notices. Cross-module writes go through the owning module's public application operations. |
| Aggregates | Event and Session are separate roots. EventRegistration and SessionReservation are separate roots. An event registration grants event admission. Only a confirmed same-event parent can reserve a restricted session. A bookmark grants no admission. |
| Dependencies | Domain and application compile against JDK, their own contracts and a small shared kernel. Constructor-injected outer adapters supply JDBC, security, HTTP and transactions. Cross-module bridges translate consumer-owned facts at the composition root. |
| Decisions and patterns | Root methods guard lifecycle and cancellation. Value objects protect ranges, windows and capacity. A scheduling policy evaluates room and speaker facts; two admission strategies distinguish OPEN from reserved participation. Repositories reconstitute roots; scoped query DAOs project DTOs directly. |
| Concurrency | The event row serializes same-event changes, including final-place decisions and check-in. Room and speaker rows protect allocation across events, including private drafts. Lock the ADMIN role row for active-admin changes. All writers follow the same lock order. |
| Commit and authorization | One explicit REQUIRED transaction per business command. Recheck current account and resource scope under lock, then capture server time. A failed child write or required notice rolls back the originating command. Existing attendance remains immutable. |

## Implementation order

1. Set up the Java 21 build, full Flyway schema, PostgreSQL tests and architecture checks at P0. This lets early identity and scheduling handlers query real dependency and capacity facts before later features can write them.
2. Deliver identity and draft planning in P1–P2, scheduling and publication in P3, admissions and cascades in P4, then check-in and reporting in P5.
3. Verify Must workflows through the existing HTTP adapter in P6. Deliver and verify bookmarks and synchronous notifications in P7. Run release regression, restart and reproducibility checks in P8.

## Contracts to use during implementation

| When implementing | Consult |
|---|---|
| Eligibility, lifecycle, exceptions or a discrepancy with the mock | [Business rules](business-cases.md) and [decision record](requirements-audit.md) |
| Class responsibility, package placement, module calls or pattern choice | [Architecture and domain design](architecture.md) |
| Commands, concurrent authorization, cancellation and notification effects | [Transaction, locking and security contract](transactions-security.md) |
| Migrations, constraints, persistence and reporting queries | [Database design](database.md) |
| Request/response shapes, privacy, error codes and frontend compatibility | [OpenAPI](openapi.json) and [adapter mapping](api-integration.md) |
| Acceptance criteria, test cases and milestone exits | [Verification matrix](verification.md) and [roadmap](roadmap.md) |

The [mandatory addendum](../../ecms-planning/REVIEW-AND-BASELINE-ADDENDUM.md) controls approved business semantics. This plan records their implementation details. The existing [model catalogue](models/README.md) is reference material for a separate review against the built system. Milestone acceptance uses the contracts above and executable evidence.

**Verified at planning time.** The OpenAPI 3.1 contract contains 62 operations on 48 paths. All 47 distinct method/path combinations emitted by the current HTTP adapter matched a documented operation. Java compilation, migrations, database races, live API behavior and benchmark measurements remain implementation gates.
