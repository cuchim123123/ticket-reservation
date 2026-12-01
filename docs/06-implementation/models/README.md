# Model catalogue and rendering review

The editable PlantUML and Graphviz files in this directory are the implementation-design successors to the archived v1.0 [diagram sources](../../../ecms-planning/diagrams/README.md). Each source has a matching standalone SVG in rendered/. Use the vector version for the report. A sequence and its same-numbered class plate form one design specification.

## Analysis and design figures

| Figure | Reading guide |
|---|---|
| [Actor goals](rendered/use-cases.svg) · [source](use-cases.puml) | Visitor is an anonymous browsing role. Four account roles specialize Account holder. Speaker is a business concept. |
| [Domain model](rendered/domain.svg) · [source](domain.puml) | Business identities and relationship multiplicities. Attendance and cancellation are independent facts. |
| [Conceptual ERD](rendered/chen.svg) · [source](chen.dot) | Complete Chen overview. Read min–max next to an entity as its participation in the relationship. Underlines identify independent business identities. Attendance and saved items depend on their parent relationship. |
| [Programme and facilities](rendered/chen-programme.svg) · [source](chen-programme.dot) | Roles, ownership, staff, rooms and zero-to-many speakers. A draft session may have no room. |
| [Admissions and attendance](rendered/chen-admission.svg) · [source](chen-admission.dot) | User/event participation, optional entry records and the staff member recording them. |
| [Personal agenda and notices](rendered/chen-personal.svg) · [source](chen-personal.dot) | A notice concerns one event and can concern zero or one session. Bookmarks refer to a particular registration. |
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
| [Cancellation interaction](rendered/cascade-detail.svg) · [source](cascade-detail.puml) | Recipient snapshot, dependent writes, optional session association, rollback propagation. |
| [Logical ERD](rendered/logical.svg) · [source](logical.puml) | Entity keys, normalized associations and cardinality across all 15 relations. |
| [Physical ERD · accounts and programme](rendered/physical-1.svg) · [source](physical-1.puml) | Column names, SQL types, optionality, defaults, identifiers and references. |
| [Physical ERD · admissions and attendance](rendered/physical-2.svg) · [source](physical-2.puml) | Registration/reservation row shape and one attendance per parent. |
| [Physical ERD · personal features](rendered/physical-3.svg) · [source](physical-3.puml) | Same-event links and optional notification subject. Full checks, indexes, defaults and privileges in dictionary. |

## Use-case figure sets

SSDs show only the actor and ECMS. ADs show business choices and outcomes. SDs introduce application participants, current authority, mutex acquisition, method calls, returned facts, persisted effects and the REQUIRED transaction outcome. CD plates show the invoked operations on their owning classes or interfaces. Lifeline returns and callback execution annotations describe control flow. They do not introduce public application operations. Composite scope and FKs are detailed in the [dictionary](../database.md).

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

The callback shown on a handler lifeline is its local work passed to TransactionRunner.required. The first failing validation or JDBC call aborts all subsequent steps. The runner commits only a successful callback and propagates any failure after rollback. For the two organizer cancellations follow the expansion in cascade-detail. A generic infrastructure failure inside any depicted call takes the same rollback path. See the [lock matrix](../transactions-security.md) for precise row sets and the [use cases](../business-cases.md) for externally observable guarantees.

## Render and review record

Render the canonical figures on Windows with Java, PlantUML 1.2024.8 and Graphviz 12.2.1 available. The script forces UTF-8, sets GRAPHVIZ_DOT, renders each source and parses the resulting SVG. From the repository root run:

```powershell
./docs/06-implementation/models/render.ps1 -PlantUmlJar 'C:/tools/plantuml-1.2024.8.jar'
```

The archived 30 PlantUML inputs were also submitted to the renderer. The original combined component/deployment source failed at line 4 and the original participation-state source failed at line 14. The other 28 rendered. The original Chen DOT rendered with a font fallback. These historical files remain intact. Use components, deployment and participation-state from this directory for the corrected models.

Review used raster contact sheets of the rendered SVGs to inspect boundaries, titles, branches, participant columns, cardinalities and page proportions. The initial operation class figures formed a very wide single row. They were rearranged into multiple rows. Repeated edge labels in the module dependency diagram and a crossing note in the session lifecycle were removed. The overall Chen model retains all relationships; the three focused plates give larger text for print. For a report page use the relevant focused diagram beside its use case, with full-size SVGs available for dense sequences. These diagrams describe the planned Java implementation. P8 requires a signature and behavior comparison with the built backend.
