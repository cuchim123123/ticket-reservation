# PostgreSQL design and data dictionary

Thirteen core relations implement FR-01–15,17–20,23. The last two add FR-16/22. Identity owns authentication records, planning owns the programme, participation owns admissions and attendance. Public schema with these table names is sufficient. Flyway history is technical metadata. Links below each table refer to stable business identities. No foreign key cascades delete business history.

## Dictionary

Within each column list, `?` alone marks nullable. Other columns are explicitly NOT NULL. `=value` denotes a database default, quoted strings in migrations. All other values must be supplied. UUID PKs are application-generated random UUIDs except fixed demo fixtures. Association and attendance PKs reuse existing IDs. SQL CHECK tests below are required database constraints unless described as domain guards. Composite primary keys combine all columns marked PK in that relation. All FKs have ON UPDATE RESTRICT and ON DELETE RESTRICT. Table owners here denote module responsibilities.

### roles

**Owner** identity.  
**Columns** `code text PK`.  
**Integrity** Four seeded codes ADMIN, ORGANIZER, STAFF, ATTENDEE. CHECK membership. ADMIN row serializes account access changes.  
**Access** Primary key supports guard and FK checks.

### users

**Owner** identity.  
**Columns** `id uuid PK`, `email text UQ`, `display_name text`, `password_hash text`, `role_code text FK:roles.code`, `active boolean =true`, `session_version bigint =0`.  
**Integrity** Normalized unique nonblank email (email = lower(btrim(email))); nonblank display_name and password_hash. One immutable user ID. CHECK session_version >= 0. Increment the version atomically on active-to-inactive transitions to revoke existing sessions permanently. Store encoded credential only.  
**Access** Unique email supports login. Index (role_code,active,id) for admin guard/eligible staff.

### venues

**Owner** planning.  
**Columns** `id uuid PK`, `name text`, `address text =''`, `active boolean =true`.  
**Integrity** Nonblank name. Address is plain text and may be empty.  
**Access** Primary key and organizer catalogue page by name,id.

### rooms

**Owner** planning.  
**Columns** `id uuid PK`, `venue_id uuid FK:venues.id`, `name text`, `capacity integer`, `active boolean =true`.  
**Integrity** Nonblank name; unique index on (venue_id,lower(btrim(name))); capacity > 0. Parent immutable on update.  
**Access** Unique index supports venue lookup; primary key supports mutex.

### speakers

**Owner** planning.  
**Columns** `id uuid PK`, `name text`, `bio text =''`, `contact_email text ?`, `active boolean =true`.  
**Integrity** Nonblank name. Optional contact email checked by application, blank normalized to NULL. No login relationship.  
**Access** Primary key and name/id catalogue ordering.

### events

**Owner** planning.  
**Columns** `id uuid PK`, `organizer_id uuid FK:users.id`, `title text`, `description text =''`, `type text`, `timezone text`, `starts_at timestamptz(3)`, `ends_at timestamptz(3)`, `capacity integer`, `registration_opens_at timestamptz(3)`, `registration_closes_at timestamptz(3)`, `cancellation_deadline timestamptz(3)`, `status text =DRAFT`, `published_at timestamptz(3) ?`.  
**Integrity** Nonblank title and timezone; valid IANA zone in domain. Type ∈ CONFERENCE, SEMINAR, WORKSHOP, SYMPOSIUM, MEETING. Capacity > 0. start < end, open < close ≤ start, open ≤ deadline ≤ start. Status ∈ DRAFT/PUBLISHED/ONGOING/COMPLETED/CANCELLED. DRAFT requires NULL published_at; PUBLISHED/ONGOING/COMPLETED require non-NULL; CANCELLED allows either. Published_at < starts_at whenever set.  
**Access** (organizer_id,status,id) owner scope and dependency guard; (status,starts_at,id) browse.

### event_staff_assignments

**Owner** planning.  
**Columns** `event_id uuid PK FK:events.id`, `user_id uuid PK FK:users.id`.  
**Integrity** Composite PK (event_id,user_id). Only active STAFF newly assignable, enforced under U/E. Retain terminal assignments unless removed before terminal state.  
**Access** (user_id,event_id) supports staff list and account references.

### sessions

**Owner** planning.  
**Columns** `id uuid PK`, `event_id uuid FK:events.id`, `title text`, `description text =''`, `admission_mode text`, `capacity integer`, `status text =DRAFT`, `public_at timestamptz(3) ?`, `room_id uuid ? FK:rooms.id`, `starts_at timestamptz(3) ?`, `ends_at timestamptz(3) ?`, `reservation_opens_at timestamptz(3) ?`, `reservation_closes_at timestamptz(3) ?`.  
**Integrity** UNIQUE(id,event_id) for scoped references. Nonblank title; capacity > 0; mode OPEN/RESERVATION_REQUIRED; status DRAFT/SCHEDULED/CANCELLED. Apply complete row-shape rules below.  
**Access** (event_id,status,starts_at,id) agenda and publication; (room_id,starts_at,ends_at) WHERE status='SCHEDULED' for conflicts and running guards.

### session_speakers

**Owner** planning.  
**Columns** `session_id uuid PK FK:sessions.id`, `speaker_id uuid PK FK:speakers.id`.  
**Integrity** Composite PK (session_id,speaker_id). No time allocation for draft links.  
**Access** (speaker_id,session_id) for cross-event speaker conflicts.

### event_registrations

**Owner** participation.  
**Columns** `id uuid PK`, `event_id uuid FK:events.id`, `attendee_id uuid FK:users.id`, `code text UQ`, `status text =CONFIRMED`, `registered_at timestamptz(3)`, `cancelled_at timestamptz(3) ?`.  
**Integrity** UNIQUE(id,event_id); unique opaque nonblank code for lifetime; confirmed/cancelled timestamp consistency. Partial UNIQUE(event_id,attendee_id) WHERE status='CONFIRMED'.  
**Access** (event_id,status) count; (attendee_id,registered_at DESC,id) personal histories.

### session_reservations

**Owner** participation.  
**Columns** `id uuid PK`, `event_id uuid`, `registration_id uuid`, `session_id uuid`, `status text =CONFIRMED`, `reserved_at timestamptz(3)`, `cancelled_at timestamptz(3) ?`.  
**Integrity** Composite FK (registration_id,event_id) → event_registrations(id,event_id); (session_id,event_id) → sessions(id,event_id). Same status/timestamp rule. Partial UNIQUE(registration_id,session_id) WHERE status='CONFIRMED'.  
**Access** (session_id,status) occupancy and history; (registration_id,status) children and personal overlap.

### event_attendance

**Owner** participation.  
**Columns** `registration_id uuid PK FK:event_registrations.id`, `staff_id uuid FK:users.id`, `checked_in_at timestamptz(3)`.  
**Integrity** Append-only, exactly one row per attended registration, historical staff retained.  
**Access** Primary key for desk duplicate lookup and reports.

### session_attendance

**Owner** participation.  
**Columns** `reservation_id uuid PK FK:session_reservations.id`, `staff_id uuid FK:users.id`, `checked_in_at timestamptz(3)`.  
**Integrity** Append-only, exactly one row per attended reservation, historical staff retained.  
**Access** Primary key for desk duplicate lookup and reports.

### agenda_items

**Owner** participation.  
**Columns** `registration_id uuid PK`, `session_id uuid PK`, `event_id uuid`, `created_at timestamptz(3)`.  
**Integrity** Composite PK (registration_id,session_id); same two composite FKs as reservations. Stores independent bookmarks only.  
**Access** Primary key for owner agenda and idempotent replacement.

### notifications

**Owner** participation.  
**Columns** `id uuid PK`, `user_id uuid FK:users.id`, `event_id uuid FK:events.id`, `session_id uuid ?`, `type text`, `title text`, `message text`, `created_at timestamptz(3)`, `read_at timestamptz(3) ?`.  
**Integrity** Composite FK (session_id,event_id) → sessions(id,event_id) MATCH SIMPLE; nonnull event_id separately references events even when session_id is null. CHECK type in trigger matrix, nonblank title/message and read_at NULL or ≥ created_at.  
**Access** (user_id,created_at DESC,id) supports inbox, including unread filter.

## Row shapes, retention and database privileges

For sessions, distinguish a complete allocation from an empty one using explicit IS NULL / IS NOT NULL predicates on room, starts_at and ends_at. DRAFT requires empty allocation and NULL public_at. SCHEDULED requires complete allocation and starts_at < ends_at. CANCELLED preserves either a complete former allocation or an empty cancelled draft. A public_at value requires a complete allocation. OPEN or an empty allocation requires both reservation columns NULL. A complete reserved allocation requires both NOT NULL, opens_at < closes_at ≤ starts_at. Never rely on UNKNOWN in SQL CHECK to reject a missing value. Row-level checks on events use the same explicit null cases.

Both participation status columns are limited to CONFIRMED/CANCELLED. CONFIRMED requires cancelled_at IS NULL. CANCELLED requires cancelled_at IS NOT NULL and ≥ creation time. Registration, reservation, assignment targets and event/session parent references are immutable. Enforce mutable-field allowlists through narrow UPDATE statements. Split migration owner and runtime DB role. Grant runtime SELECT/INSERT only on attendance, no UPDATE/DELETE/TRUNCATE. Use explicit grants on other tables, including DELETE only where set replacement/removal requires it (staff, speaker links and bookmarks). No web path deletes a history row. An administrator changing roles does not rewrite a recorded staff ID. Fixed demo reset recreates only a dedicated disposable demo database through an explicit operator action.

The schema can prove linkage, positive quantities, unique active records and unique attendance. The event mutex protects capacity and personal overlap, resource mutexes protect cross-event overlaps and invalidating deactivation. Multi-table state/role/window decisions belong to the domain with locked facts. One database transaction commits every affected root. No materialized counters, event log, session table for authentication, lock table or trigger-based workflow.

## JDBC persistence and read models

| Path | Mapper/read strategy | Verification |
|---|---|---|
| Event / Session writes | Explicit column aliases and typed IDs/enums, timestamptz ↔ Instant, named zone separately. EventMapper.restore maps one row; SessionMapper restores nullable Allocation as a unit and loads the bounded speaker-ID set by session. Replace membership via set difference. | Round-trip draft and cancelled-unallocated, published/private scheduled and cancelled-public rows. Invalid stored shape must fail visibly. |
| Account / catalog | AccountMapper restores hash only for credential or protected write path. Catalog mappers reconstruct one venue/room/profile per root. Compare normalized email and scoped folded room name; named unique indexes translate errors. | Duplicate across sessions, immutable venue and credential omitted from JSON. |
| Registration / reservation / attendance | Distinct row mappers reconstruct active or cancelled root; resolve immutable parent before event mutex, reload under mutex. Read attendance by primary key. Save only changed fields. Compare returned row count to expected. | Multiple historical rows with different IDs/codes, old attendance read after organizer cancellation. |
| Scope and allocation facts | Parameterized EXISTS/COUNT for confirmed facts, session booking history, time overlap (existing.start < proposed.end AND proposed.start < existing.end), excluding self/cancelled. Use all events, including private drafts. | SQL must give same answers as pure boundary tests, never disclose another owner's private title. |
| Browse / workspace / desk | JdbcEventReadDao uses public visibility/owner/assignment predicates; event selector subqueries grouped by event; project distinct referenced venues. Fetch bounded-purpose sets once per scoped bundle, no query per row. | No duplicate event from multiple rooms; no public private fields. |
| Personal / agenda | JdbcParticipationReadDao scopes registration by current attendee, joins same-event reservations, bookmark flag and session public_at. UNION of active reservation and bookmark keys, group flags into one row. Sort start/room/ID. | Cancel one of two flags, cancel parent and re-register; old history/attendance retained. |
| Participants / report | JdbcParticipantsDao filters scope/status/attendance before count/page. JdbcReportDao aggregates registrations, event attendance, session reservations and session attendance independently before joining; LEFT JOIN session totals for zero. Cast numerator to numeric before division; NULLIF(confirmed,0). | No registration multiplier from multiple reservations; historical cancellations and early attendance included, OPEN counts NULL. |
| Notification | JdbcNoticeDao filters recipient, orders created_at DESC/id, returns nullable read timestamp and safe content. | Two owners may read only their own; repeat mark preserves original instant. |

## Migration dependencies and seed

V1 identity roles/users, seed the four role codes. V2 planning catalogues, events and assignments referencing users. V3 sessions, allocation indexes and speaker membership. V4 registrations/reservations, composite and partial unique constraints. V5 attendance and restrictive grants. V6 agenda_items and notifications. Each change is forward-only and versioned; validate Flyway checksums on upgrade and clean startup. Create runtime grants when introducing each table. The runtime principal needs SELECT and sufficient column UPDATE privilege to take the ADMIN guard row lock on roles. Seed all four codes under the migration owner; offer no role-catalogue mutation endpoint. Apply V1–V6 at P0 and verify the complete schema under the runtime grants. Feature handlers arrive at their respective milestones. This allows early reference checks, workspace counts, cancellation guards and history joins to read real tables from their first implementation. A local bootstrap command provisions the first active admin from environment-supplied credentials through the encoder if the database has none, using the ADMIN guard. No universal production password in SQL. Optional deterministic dev/demo profile and expected counts are specified in the roadmap.

Use the [logical and physical plates](models/README.md) for PK/FK structure. The Chen model expresses business participation, including the optional session on a notification, without storage types, foreign keys or technical metadata.
