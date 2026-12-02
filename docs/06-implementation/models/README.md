# Model catalogue and rendering review

Each source has a matching standalone SVG in `rendered/`. The ERDs, system sequences, design sequences and activities describe the implemented application. The class plates and other design figures retain their planning baseline. Earlier paths for the reviewed diagrams are listed in the [planning diagram inventory](../../../ecms-planning/diagrams/README.md).

## Analysis and design figures

| Figure | Reading guide |
|---|---|
| [Actor goals](rendered/use-cases.svg) · [source](use-cases.puml) | Visitor is an anonymous browsing role. Four account roles specialize Account holder. Speaker is a business concept. |
| [Domain model](rendered/domain.svg) · [source](domain.puml) | Business identities and relationship multiplicities. Attendance and cancellation are independent facts. |
| [Conceptual ERD](rendered/chen.svg) · [source](chen.dot) | Each row is a Chen relationship. Repeated entity names refer to the same concept. Read min–max next to an entity as its participation in that relationship. Double outlines mark dependent entities and their identifying relationships. |
| [Programme and facilities](rendered/chen-programme.svg) · [source](chen-programme.dot) | Roles, ownership, staff, rooms and zero-to-many speakers. A draft session may have no room. |
| [Admissions and attendance](rendered/chen-admission.svg) · [source](chen-admission.dot) | Event and session admission, the staff member recording each entry, and event or session waitlists. |
| [Personal agenda and notices](rendered/chen-personal.svg) · [source](chen-personal.dot) | Saved items belong to a registration and a session. Attendees can subscribe independently of registration. Current reminder and lifecycle notices concern an event. |
| [Event state machine](rendered/event-state.svg) · [source](event-state.puml) | Guarded publish/start/complete/cancel and missed-start completion. |
| [Session state machine](rendered/session-state.svg) · [source](session-state.puml) | Allocation, publicAt, frozen windows and cancellation. |
| [Participation state machines](rendered/participation-state.svg) · [source](participation-state.puml) | Separate parent and child lifecycles, immutable attendance and atomic cascading cancellation. |
| [Business module dependencies](rendered/dependencies.svg) · [source](dependencies.puml) | Compile-time source rule. Bootstrap knows the three sibling modules; shared knows none. |
| [Package dependencies](rendered/packages.svg) · [source](packages.puml) | Framework-independent domain/application and incoming/outgoing adapters. |
| [Component model](rendered/components.svg) · [source](components.puml) | Runtime calls between business capabilities via bridges under a shared local transaction. |
| [Deployment](rendered/deployment.svg) · [source](deployment.puml) | Browser, single servlet instance and PostgreSQL. Server-side session lives with the application. |
| [Aggregate relationships](rendered/roots.svg) · [source](roots.puml) | References between roots by ID, composed allocation value, separate attendance identities. |
| [Identity design](rendered/identity-design.svg) · [source](identity-design.puml) | Account access change, serialized admin guard, dependency facts and adapter. |
| [Strategy participants](rendered/admission-strategy.svg) · [source](admission-strategy.puml) | Context, selection and two substitutable policies. SD-06 shows the invocation. |
| [JDBC and transaction adapters](rendered/persistence-design.svg) · [source](persistence-design.puml) | Direction of implementation dependencies, creation vs restoration and transaction-bound persistence. |
| [CQRS report classes](rendered/read-design.svg) · [source](read-design.puml) | Read port, direct SQL projection and typed result. |
| [Authorized report read](rendered/read-sequence.svg) · [source](read-sequence.puml) | Same-snapshot scope and count calculations. See database.md for grouping. |
| [Cancellation facade and bridge](rendered/cascade-classes.svg) · [source](cascade-classes.puml) | Provider public operations and owned writes. These are the extension lifelines for SD-10/11. |
| [Cancellation interaction](rendered/cascade-detail.svg) · [source](cascade-detail.puml) | Published-event notices precede registration cancellation. Each cascade clears waits and cancels confirmed participation within the planning transaction. |
| [Logical ERD](rendered/logical.svg) · [source](logical.puml) | Keys and cardinalities for the 20 application and archive tables created through Flyway V11. The migration archive has no declared key or foreign keys. |
| [Physical ERD · accounts and programme](rendered/physical-1.svg) · [source](physical-1.puml) | Column names, SQL types, optionality, defaults, identifiers and references. |
| [Physical ERD · admissions and attendance](rendered/physical-2.svg) · [source](physical-2.puml) | Confirmed-only uniqueness, one attendance per parent and waitlist uniqueness including event-only entries. |
| [Physical ERD · personal features](rendered/physical-3.svg) · [source](physical-3.puml) | Agenda items, subscriptions, reminder jobs, deduplicated inbox records and the V11 archive. The schema retains an optional same-event session reference on notifications. |

## Use-case figure sets

SSDs show requests and outcomes at the ECMS boundary. ADs show business decisions. SDs trace the corresponding controller and handler calls. The transaction frame marks work within a single commit or rollback. In the planning handlers, `lockOwned` checks the current organizer, locks the event and verifies ownership. Allocation locks cover venues, rooms and speakers in that order. The report uses a repeatable-read snapshot.

| Use case | Black-box system sequence | Activity | Design interactions | Design classes |
|---|---|---|---|---|
| UC-01 · Create event | [SSD-01](rendered/SSD-01.svg) · [source](SSD-01.puml) | — | [SD-01](rendered/SD-01.svg) · [source](SD-01.puml) | [CD-01](rendered/CD-01.svg) · [source](CD-01.puml) |
| UC-02 · Schedule session | [SSD-02](rendered/SSD-02.svg) · [source](SSD-02.puml) | [AD-01](rendered/AD-01.svg) · [source](AD-01.puml) | [SD-02](rendered/SD-02.svg) · [source](SD-02.puml) | [CD-02](rendered/CD-02.svg) · [source](CD-02.puml) |
| UC-03 · Replace session speakers | [SSD-03](rendered/SSD-03.svg) · [source](SSD-03.puml) | — | [SD-03](rendered/SD-03.svg) · [source](SD-03.puml) | [CD-03](rendered/CD-03.svg) · [source](CD-03.puml) |
| UC-04 · Publish event | [SSD-04](rendered/SSD-04.svg) · [source](SSD-04.puml) | — | [SD-04](rendered/SD-04.svg) · [source](SD-04.puml) | [CD-04](rendered/CD-04.svg) · [source](CD-04.puml) |
| UC-05 · Register for event | [SSD-05](rendered/SSD-05.svg) · [source](SSD-05.puml) | [AD-02](rendered/AD-02.svg) · [source](AD-02.puml) | [SD-05](rendered/SD-05.svg) · [source](SD-05.puml) | [CD-05](rendered/CD-05.svg) · [source](CD-05.puml) |
| UC-06 · Reserve session | [SSD-06](rendered/SSD-06.svg) · [source](SSD-06.puml) | [AD-03](rendered/AD-03.svg) · [source](AD-03.puml) | [SD-06](rendered/SD-06.svg) · [source](SD-06.puml) | [CD-06](rendered/CD-06.svg) · [source](CD-06.puml) |
| UC-07 · Cancel event registration | [SSD-07](rendered/SSD-07.svg) · [source](SSD-07.puml) | [AD-04](rendered/AD-04.svg) · [source](AD-04.puml) | [SD-07](rendered/SD-07.svg) · [source](SD-07.puml) | [CD-07](rendered/CD-07.svg) · [source](CD-07.puml) |
| UC-08 · Check in reserved session | [SSD-08](rendered/SSD-08.svg) · [source](SSD-08.puml) | [AD-05](rendered/AD-05.svg) · [source](AD-05.puml) | [SD-08](rendered/SD-08.svg) · [source](SD-08.puml) | [CD-08](rendered/CD-08.svg) · [source](CD-08.puml) |
| UC-09 · Check in event | [SSD-09](rendered/SSD-09.svg) · [source](SSD-09.puml) | — | [SD-09](rendered/SD-09.svg) · [source](SD-09.puml) | [CD-09](rendered/CD-09.svg) · [source](CD-09.puml) |
| UC-10 · Cancel event | [SSD-10](rendered/SSD-10.svg) · [source](SSD-10.puml) | — | [SD-10](rendered/SD-10.svg) · [source](SD-10.puml) | [CD-10](rendered/CD-10.svg) · [source](CD-10.puml) |
| UC-11 · Cancel session | [SSD-11](rendered/SSD-11.svg) · [source](SSD-11.puml) | — | [SD-11](rendered/SD-11.svg) · [source](SD-11.puml) | [CD-11](rendered/CD-11.svg) · [source](CD-11.puml) |

The source contracts for these figures are the [schema migrations](../../../backend/src/main/resources/db/migration), the [planning commands](../../../backend/src/main/java/ecms/modules/planning/application/commands) and the [participation commands](../../../backend/src/main/java/ecms/modules/participation/application/commands).

## Render and review record

The reviewed figures were rendered with Java 21, PlantUML 1.2026.10 and Graphviz 12.2.1. To regenerate the whole catalogue on Windows, run the following from the repository root.

```powershell
./docs/06-implementation/models/render.ps1 -PlantUmlJar 'C:/tools/plantuml.jar'
```

Use the focused ERDs for individual subject areas. Open a standalone SVG at full size to read its attributes and cardinalities.
