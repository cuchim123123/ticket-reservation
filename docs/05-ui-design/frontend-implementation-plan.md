# ECMS frontend implementation plan

**Planning baseline v1.1 · 1 December 2026 · Requirements Analysis and Design**

Build one React and strict TypeScript client in `frontend/`. The central demonstration follows a schedule from the organizer’s timetable to the attendee’s reservation, the staff member’s check-in and the organizer’s report. Each screen reads the result of the preceding action. Deliver all 20 Must requirements, then the FR-16 personal agenda. FR-22 in-app notifications are preferred if time permits. FR-21 is deferred.

This document specifies future screens, adapter behavior and acceptance tests. The supplied bundle contains planning material. Implementation, Java integration, test results and presentation evidence remain future deliverables.

| For this task | Start here |
|---|---|
| Design or review a screen | [Routes and access](#2-routes-navigation-and-screen-contracts) · [Timetable and design system](#3-interaction-and-visual-design) · [Workflow rules](#4-workflow-rules-and-exception-behavior) |
| Implement an adapter or rehearse a role | [Architecture and API](#5-frontend-architecture-and-api-integration) · [Demo fixtures and script](#6-stateful-mock-adapter-and-demonstration) |
| Prepare acceptance evidence | [FR-to-screen matrix and tests](#7-requirements-use-cases-and-acceptance) · [Open decisions and delivery gates](#8-decisions-unresolved-contracts-and-delivery-gates) |

## 1. Authority and scope

| Authority | How to use it |
|---|---|
| [Handoff](../../ecms-planning/START-HERE.md) and [master plan](../../ecms-planning/ECMS-Planning.md) | GOV-001 B, BA-001 B, DEC-001 B and DEC-002 B govern scope, the single organization, hybrid admission and the approved modular monolith. Preserve the FR, BR and UC identifiers. |
| [Mandatory addendum](../../ecms-planning/REVIEW-AND-BASELINE-ADDENDUM.md) | Apply its delegated corrections wherever the earlier master, diagram, test description or wireframe differs. Sections 3, 4 and 7 govern the visible behavior and contracts. |
| [API and tests](../../ecms-planning/api-and-tests.md), [wireframes](../../ecms-planning/diagrams/ui-wireframes.md) and [diagram inventory](../../ecms-planning/diagrams/README.md) | Reuse operation names, screen intents and test IDs. The inventories and draft UML need P0 reconciliation before they can serve as implementation contracts. |
| [Examination rubric](../../ecms-planning/examination-rubric.md) and [execution contract](../../ecms-planning/AGENT-EXECUTION.md) | Plan distinct evidence for the UI prototype and live Java demonstration. Follow P0–P8 gates. Preserve the original handoff as audit history. |

One account holds one of four roles. A visitor can browse anonymously. A speaker is a managed profile. Administrator role management means assigning an existing role to an eligible account. Organizer attendee management means authorized search and inspection of registrations, reservations and attendance. Event Staff perform check-in on assigned events. The approved scope provides neither custom permission design nor manual editing of attendee status.

| Concept | Visible consequence | Effect on capacity and history |
|---|---|---|
| Event registration | A confirmed attendee receives an opaque registration code for that event. | Uses one event place until cancellation. Check-in preserves confirmation. |
| OPEN session | A confirmed event attendee can walk in. The agenda identifies open access. | Physical occupancy is managed on site. There is no reservation, guaranteed seat or session attendance count. |
| RESERVATION_REQUIRED session | A confirmed registration in the same event enables a separate reservation, subject to eligibility. Staff use the **event registration code** at the reserved session desk. | A confirmed reservation uses one session place. Cancellation releases it. |
| Bookmark (FR-16) | “Save to agenda” adds a personal reminder. A reserved session appears automatically, even without a bookmark. | Bookmarks may overlap. They create no booking or attendance record. |
| Attendance | Show the event or reserved-session check-in timestamp beside the relevant record. | Each registration or reservation can have one immutable attendance record. Repeating a valid check-in returns the original. |

## 2. Routes, navigation and screen contracts

These are **browser routes**. HTTP operations appear in §5. All routes support direct entry, refresh and browser history. A protected deep link first resolves the current user. A successful sign-in returns to an authorized same-origin destination or to the role home. Browser route parameters identify resources. The API establishes access to each resource on every protected read and write.

| Shell | Navigation and scope |
|---|---|
| Public | Browse events → event detail and agenda → sign in when an attendee action requires it. `/` opens browse. Public pages remain readable with any role signed in. |
| Administrator | Users → user editor. A single role selector and active status belong to each account. |
| Organizer | Events · Venues & rooms · Speakers. Opening an owned event pins its name, status, event-zone dates and tabs for Overview, Sessions & schedule, Staff, Attendees and Reports. |
| Event Staff | Assigned events → event desk → Event check-in, Reserved session check-in or Attendees. Keep event and selected session visible above the code field. |
| Attendee | Browse · My registrations · Personal agenda (FR-16) · Notifications (FR-22 when enabled). My reservations is reachable from My registrations and each registration detail from the Must release onward. |

**Common screen behavior.** A list initially shows a labeled loading region, then rows, a first-use empty state with the permitted next action, or a filtered-empty state with “Clear filters.” A detail or editor loads its identity, data and permissions before enabling actions. Query failure gives an inline Retry action. Submit retains inputs, prevents double submission, and shows the outcome near the control. Success updates the durable row, status or detail, with one brief announcement. A denied or expired session clears inaccessible content and offers the appropriate sign-in or role home. These states apply to every route below. The final column specifies the behavior that differs by screen.

| Screen | Browser route and audience | Content, actions and distinguishing states |
|---|---|---|
| S01 Sign in | `/login`, all | Labeled email and password, submit, account/logout in the signed-in shell. Generic credential failure, expired session and CSRF recovery are distinct from a network failure. |
| S02 Accounts | `/admin/users`, `/admin/users/new`, `/admin/users/:uid/edit`, ADMIN | Search by name/email, filter by role/active, create, edit, assign role, deactivate. Confirm deactivation. Attach duplicate email to its field. Keep a blocked change in the editor and show last-admin or dependency reason. |
| S03 Owned events | `/organizer/events`, `/organizer/events/new`, ORGANIZER | Search/status filter, dates, confirmed count and capacity. “Create event” opens fields for title, description, type, zone, start/end, registration window, cancellation deadline and capacity. Success opens the new draft. |
| S04 Overview | `/organizer/events/:eid`, `…/:eid/edit`, owner | Show dates, distinct derived venues, windows, capacity and stage. Edit, publish, cancel, start or complete as allowed. Publish blockers link to the specific field/session. Cancellation confirmation describes its dependent records. |
| S05 Schedule | `/organizer/events/:eid/schedule`, `…/schedule/new`, `…/schedule/:sid`, owner | Room timetable, day agenda, unscheduled queue and session editor. Create/edit session, place it, replace speakers or cancel. Empty day and empty queue have separate meanings. Conflicts keep the attempted input alongside the saved allocation (§3). |
| S06 Facilities | `/organizer/venues`, `/organizer/rooms`, each with `/new` and `/:id/edit`, ORGANIZER | Venue name, address, active state. Room name, venue, positive capacity, active state. Group rooms by venue. Explain blocked deactivation/shrink and keep venue read-only on existing rooms. |
| S07 Speakers | `/organizer/speakers`, `/new` and `/:id/edit` beneath it, ORGANIZER | Name, bio, optional contact email, active state. Search/select active profiles in the scheduler. Show a dependency error on blocked deactivation. |
| S08 Staff | `/organizer/events/:eid/staff`, owner | Current assignments, eligible staff picker, review additions/removals, save the complete selection. Empty assignment offers the picker. On rejection retain the proposed selection and reload eligible options. |
| S09 Participants | `/organizer/events/:eid/attendees` or `/staff/events/:eid/attendees`, owner or assigned STAFF | Event registrations and reserved-session lists, search and status/attendance filters, bounded pages. Separate admission status from attendance time. Show “No reservations yet” for an empty reserved list. An OPEN session has no such list. |
| S10 Report | `/organizer/events/:eid/report`, owner | Event counts and rate, followed by per-session mode, capacity, confirmed, cancelled, checked-in and rate. Initial zero counts, unavailable metrics and query failure each have their own rendering (§4). |
| S11 Discovery | `/events`, public | Public event list by date, filter by type, readable zone/date, location or multiple venues, lifecycle. Empty search can be cleared. |
| S12 Event and agenda | `/events/:eid`, `/events/:eid/agenda`, public plus personal actions for ATTENDEE | Day, time, room, speakers, mode. Register, view registration, reserve/cancel, bookmark if enabled. Closed/full show a reason. Hidden or cancelled event deep links show unavailable. History opens via S13. |
| S13 My participation | `/me/registrations`, `/me/registrations/:rid`, `/me/reservations`, ATTENDEE owner | Current and historical rows, code on the owner’s confirmed detail, related reservations, attendance and cancellation deadlines. Confirm a cancellation and show its effects. A cancelled historical registration has no usable code action. |
| S14 Staff home | `/staff/events`, `/staff/events/:eid`, assigned STAFF | Assigned list → event summary with windows and scheduled sessions → desk or participant list. No assignments gives a simple empty state. An unassignment clears cached event data on revalidation. |
| S15 Event desk | `/staff/events/:eid/check-in`, assigned STAFF | Event context, manual code input, submit, result and link to attendance list. Distinguish recorded, already recorded with original time, and rejected. Return focus to the field for the next attendee. |
| S16 Session desk | `/staff/events/:eid/sessions/:sid/check-in`, assigned STAFF | Select a scheduled reserved session from S14. Pin room/time and session title above input. A missing parent check-in links to S15. Invalid linkage, closed window and existing attendance give distinct feedback. |
| S17 Personal agenda | `/me/agenda?eventId=…`, ATTENDEE owner, FR-16 | Event picker and chronological merged entries. Each row says “Reserved”, “Bookmarked” or both. Retain an independent bookmark after reservation cancellation. Empty state links to that event’s agenda. |
| S18 Notifications | `/me/notifications`, ATTENDEE owner, FR-22 | Dated inbox, unread indication and mark-read. Link to accessible event, registration or session context, including historical detail where applicable. Empty inbox shows “No notifications.” |

For the management forms, use a page on direct navigation. A wide-screen schedule selection may open the same editor beside the timetable. Closing it restores focus to its originating session or the add control. Desktop tabs become a labeled, scrollable tab row or section menu on narrow screens. Keep logout accessible at every width.

## 3. Interaction and visual design

**Room timetable.** Default the organizer to the event’s first relevant day. Day selection allows every event date. Use a vertical time axis and one column per room, grouped by venue. Position session blocks by actual start and duration, sharing the same scale across rooms. Two sessions at 10:00 must appear side by side. Provide a chronological agenda toggle with the same day/room filters and selection. The attendee defaults to the agenda. A separate month calendar adds little information to a single event.

Illustrative wide-screen arrangement for a future event, in its local time. The figures are a proposed demo state after scheduling.

```text
Sessions & schedule      Thu 3 Dec ▾    Timetable / Agenda     Add session
Asia/Ho_Chi_Minh         Room: All ▾                         Unscheduled (0)
Time    Main Hall                   Lab B                      Studio C
09:00   Opening forum · 09:00–10:00
        Open · capacity 60
10:00                               SQL Lab · 10:00–11:00
                                    Linh · Reserved · 0/1
10:15                                                          Data Studio · 10:15–11:15
                                                               Quang · Reserved · 0/2
```

1. Create a draft with title, description, mode and positive capacity. The unscheduled queue offers “Schedule”. Selecting an empty slot can prefill day, room and start. Selecting an existing block opens its saved details. Both paths work with keyboard controls.
2. The editor shows event zone, start/end, room and its capacity, admission mode, reservation window when applicable, and existing speakers. Save schedule and Save speakers are separate operations. Indicate which edit succeeded if the other fails. An empty speaker selection is valid.
3. Field checks catch reversed intervals and a session larger than the selected room. A preview may flag visibly overlapping allocations. On save the adapter checks other events, including private drafts, and rechecks existing speakers. For a rejection, identify the resource and conflicting interval when authorized, e.g. “Lab B is occupied until 10:00. Change the start time or room.” With a private conflicting event, omit its identity and attendees. Focus the error summary, retain the proposal and keep the last saved block in place.
4. A booked reserved session exposes valid future room/speaker edits. Changing its time requires cancelling and creating a replacement. Show affected bookings in that confirmation when the response provides the count. A public session keeps its mode. A newly added draft remains in the organizer’s queue until scheduled.

**Design system.** Use a neutral canvas, white working surfaces, dark ink and one deep teal action color. Use amber for attention and red for conflicts or destructive actions, always with text or icon labels. Use a single sans serif family (Inter with a local system fallback), tabular numerals for times/counts, a 4/8 px spacing scale, thin separators and restrained focus/selection tints. Give the schedule the largest working area. Use a compact semantic table for management lists and a single-column form with related fields grouped under short legends. Use explicit labels such as “Cancel reservation” and “Cancel event”. Keep status text specific to the entity. Short transitions indicate selection, panel changes or saved state and respect reduced motion.

| Reusable building blocks | Responsibility |
|---|---|
| Role shell, workspace tabs, breadcrumb, page heading | Wayfinding, active destination and one primary action. |
| Field group, zone-aware date/time input, capacity field, searchable picker, error summary | Labels, help, validation and focus. Resource eligibility comes from the supplying feature. |
| Query-state region, filter bar, paged table, status text, outcome announcement, confirmation dialog | Consistent feedback. A toast acknowledges an outcome once. Important denials and destructive consequences remain readable inline. |
| Agenda row, room timetable, session editor, admission action, registration code panel, check-in result, report metrics | Feature components consume typed view data. Share the time/room/mode presentation between agendas. Keep attendee actions separate from organizer editing. |

**Responsive and accessible acceptance.** At desktop widths keep navigation, day columns and the editor visible when space permits. At phone widths (test at 320 and 390 CSS px), default to a day list grouped by time with venue/room on every row. Expose the same schedule edits through the form. Large tables allow column prioritization or labeled horizontal scrolling. Staff get a single-column code field, large submit target and persistent result. Support 200% zoom, keyboard-only operation, visible focus, skip-to-content, labeled regions and table headers. An equivalent list removes dependence on spatial placement or dragging. Associate field errors with inputs, focus the first error on submit, trap and restore dialog focus, announce outcomes once, and keep a screen reader’s reading order time-first. Aim for at least 4.5:1 ordinary text contrast and 44 CSS px touch targets for primary mobile actions. Measure these targets in P6.

## 4. Workflow rules and exception behavior

The UI can explain apparent eligibility. The selected adapter returns the authoritative outcome for its environment. Use one service-clock instant per command at final validation, UTC instants on the wire and the event’s IANA zone for display/input (default `Asia/Ho_Chi_Minh`). Label the zone on forms, lists spanning zones and check-in results. Detect ambiguous or nonexistent local times before converting form input to UTC. Treat opening instants as inclusive and closing instants as exclusive.

| Workflow | Required decisions and visible outcome |
|---|---|
| Accounts and access | Normalize email for uniqueness, keep user ID immutable, one active role per account. Protect the last active ADMIN. Deactivation/role removal is blocked for an owner or assigned staff member on a nonterminal event (including overdue), or an attendee confirmed on a PUBLISHED/ONGOING event. Terminal history alone permits the change. Explain the blocking reference the actor may see. On the next protected request apply current account, role, ownership and assignment. |
| Event editing | Require nonblank title, a type from CONFERENCE, SEMINAR, WORKSHOP, SYMPOSIUM, MEETING, valid zone, positive integer capacity and start before end. Require registration open < close ≤ event start and open ≤ cancellation deadline ≤ event start. The deadline may fall on either side of close. A draft edit must preserve existing schedules. Freeze start/end/zone after publication. Permit description/capacity changes on nonterminal events before end, at or above confirmed count. Derive all distinct venues from scheduled rooms. An unallocated draft can show “No rooms scheduled”. |
| Lifecycle | Publish a draft strictly before start, with at least one scheduled session and all noncancelled sessions valid and scheduled. Public browse/detail include PUBLISHED, ONGOING and COMPLETED. Hide DRAFT and CANCELLED there. Owners can start in [start,end), complete ONGOING at/after end or complete a missed-start PUBLISHED event at/after end. Cancel DRAFT even when overdue, or PUBLISHED strictly before start. Event cancellation cancels all sessions including drafts, active registrations and active reservations together, preserving history and attendance. Registered owners of historical records can still inspect previously public cancelled events through S13. |
| Sessions and resources | Add drafts to DRAFT/PUBLISHED/ONGOING events before end. Scheduling on a public event requires a future session. DRAFT → SCHEDULED or CANCELLED, SCHEDULED → CANCELLED. Drafts remain editable. Once scheduled, a session can be edited or cancelled only before it starts, and a public session cannot return to draft. Times fit within the event. A scheduled session has one active room, zero or more active speakers and capacity ≤ room capacity. Session capacity can exceed event capacity, but cannot drop below confirmed reservations. Replace speaker sets atomically. Across events, two active allocations overlap if each starts before the other ends. Exclude self and cancelled sessions/events, include scheduled sessions of draft events, permit adjacency. Room shrink/deactivation and speaker deactivation guard allocations with end > now, including running ones. Activate rooms only in active venues. An active room blocks venue deactivation. |
| Event registration and cancellation | An active ATTENDEE may hold one confirmed registration per event. Creation requires a PUBLISHED event, an open registration window and a remaining place. Success is free, automatic and returns a code. Show the names and times of overlapping confirmed event registrations before registration, in the confirmation and on the personal calendar. Registration can proceed. Full, closed and already registered have different next steps. Owner cancellation requires now strictly before deadline and no event attendance. Cancel active child reservations and release places in one operation. A repeated owner cancellation returns the cancelled record without applying side effects again. Re-registration during the window creates a new ID and code. The old code cannot admit anyone. |
| Reservation and cancellation | Require a same-event confirmed parent, a SCHEDULED reserved session, PUBLISHED/ONGOING event, now before session start and within [reservation open,close), with open < close ≤ session start. OPEN has null window fields. Freeze the reserved window after **any** reservation history. Count confirmed reservations including checked-in ones. Reject full sessions, duplicate active bookings and overlaps with confirmed session reservations across the attendee’s confirmed event registrations. Session waitlist admission checks the same overlaps. Adjacent sessions and overlapping bookmarks are allowed. Owner can cancel strictly before session start and before session check-in. A repeat returns the old cancelled state. Re-reserve under a new ID. Cancelling a session cancels active reservations there. |
| Staff and participant access | Only an owner may replace a nonterminal event’s staff set with active STAFF users. Owner and assigned staff can read scoped participant/reservation lists. Only active, currently assigned staff may check in. The code looks up a confirmed registration in the selected event. First event attendance requires PUBLISHED/ONGOING and [event start − 30 min,event end). A first reserved-session attendance additionally requires prior event attendance, the matching confirmed reservation, SCHEDULED session and [session start − 30 min,session end). Validate scope/linkage and authorization before recognizing an existing immutable row. A repeat may return its original timestamp after the window. Keep a way to submit for this lookup after close while explaining that new attendance has ended. |
| Report | Event confirmed = current confirmed registration rows (including checked-in). Cancelled = historical cancelled registration rows, even for an attendee who later re-registered. Checked-in = immutable event attendance rows. Rate = checked-in / confirmed, rendered as a percentage, or N/A if denominator is zero. Apply the same definitions to each reserved session using reservations and session attendance. For OPEN, show room/session capacity if known and N/A for reservation and attendance metrics. Never substitute current availability for observed attendance. |
| Agenda and notifications | FR-16 merges active reservations and explicit bookmarks for the current confirmed registration. Merge by session, preserve both sources and label formerly public cancelled entries unavailable where relevant. Parent cancellation hides the old registration’s bookmarks. Re-registration starts a fresh agenda. FR-22 adds in-app confirmation, cancellation and significant schedule-change notices for affected recipients. Mark-read is owner-only and idempotent. Persist notices with the triggering mutation if this feature ships. Routine success messages on forms are available in every milestone. |

## 5. Frontend architecture and API integration

### Ownership and dependencies

Use a single client entry point. Choose React Router for URLs and TanStack Query for asynchronous query state and mutation invalidation. Native form controls, React local state and CSS cover the remaining needs. Record compatible versions and a lockfile at P0 initialization. These are proposed implementation choices within the approved React/TypeScript stack.

```text
frontend/
  src/
    app/                 router, role shells, providers, adapter selection
    features/
      access/            login, session recovery, account administration
      events/            discovery, event editor and owner workspace
      resources/         venues, rooms, speakers, eligible selectors
      schedule/          session editor, timetable, day agenda
      participation/     my registrations, reservations, personal agenda
      operations/        staff assignment, participant lists, check-in desks
      reports/           event and session reporting
      notifications/     optional inbox
    api/
      contracts/         transport-neutral DTOs, inputs, errors and operation signatures
      http/              same-origin transport, CSRF, decoding, error mapping
      mock/              demo adapter, transaction store, rules, projections, clock, seeds
    shared/
      ui/                fields, dialog, table, outcome and query-state components
      time/              event-zone conversion and display
      styles/            tokens, typography, layout and focus styles
  tests/
    contract/            adapter behavior and fixtures
    browser/             multi-role user journeys
```

Feature routes compose focused components and call feature hooks such as a schedule query or reserve mutation. Hooks own the request lifecycle and invalidate related read models. The composition root supplies small typed API interfaces grouped by capability. Presentational components receive values, callbacks and pending/error state. Only adapters import transport or mock storage. Share a component or pure function when at least two consumers need the same behavior. Keep validation near the owning form, split the session editor from the timetable, and keep reporting read-only. Avoid a universal CRUD component, a global copy of API entities, or mirroring Java aggregates, repositories and handlers in the browser.

Turn on TypeScript `strict`, check indexed lookups and narrow unknown JSON, nulls and server errors at the boundary. Use discriminated unions for session mode, draft versus scheduled details, check-in result, and report metrics so a branch for OPEN cannot render a session check-in or turn N/A into zero. Forms can temporarily hold incomplete strings. Convert to typed payloads only after parsing. A new admission mode should require a deliberate UI branch and contract test.

### State and freshness

| State | Owner and update rule |
|---|---|
| Identity and access | Resolve `/auth/me` on entry and on protected revalidation. Keep current-user data and CSRF material in memory. Scope private query keys to the principal and event, cancel in-flight work and remove private data on logout, invalid session or access loss. Discard late responses from an old identity. |
| Server projections | Query keys include resource, scope, day, filters, sort and page. Refetch on navigation/focus and after mutations. Lists expose refresh for an operator who stays on the same page. Cancel superseded searches. Availability is informational until the command succeeds. |
| View and form state | Keep selected day/view, event context, filters and paging in the route/search string where shareable. Keep dirty fields, selected options, dialog and pending state local. Keep credentials and codes out of URLs, analytics, logs and persistent query caches. |
| Outcomes | Commit a visible status change only from a successful response. On a definite rejection preserve editable inputs and refetch the implicated facts. On a lost response to a write, show “Outcome unknown”, read the relevant record/list, then enable deliberate retry where appropriate. Never replay a registration, cancellation or check-in blindly. |

| Successful change | Projections to refresh |
|---|---|
| Publish, schedule, replace speakers, cancel session/event, edit resource | Owner detail, schedule and resource options, public list/agenda, affected staff desks. A cancellation also refreshes personal records, counts, agenda, report and enabled notifications. |
| Register/reserve/cancel/bookmark | Personal action state, registration/reservation detail, available places, owner/staff participant lists, report, enabled agenda/inbox. A bookmark alone refreshes personal agenda and its indicator. |
| Assign staff, edit account or role | Staff list/picker, assigned events, current access and affected private projections on the next request. |
| Check in or mark read | Check-in refreshes attendance, lists, personal detail and report. Mark-read refreshes the owner’s inbox. |

Within a client invalidate by query key. Across clients the HTTP source supplies fresh facts on the next authorized read. The demo adapter also signals changed data to other same-origin tabs after commit. The production plan requires no push service.

### Contract catalogue for P0

Use JSON under `/api/v1`. The following shapes and read choices are **frontend contract proposals** wherever the handoff gives only a route or field list. Freeze them in the shared OpenAPI or equivalent P0 specification, then use the same fixtures and signatures for both adapters. A switch at startup selects one adapter. A failed HTTP call surfaces its real error. No screen can silently switch to simulated data.

| Contract type | Minimum wire shape and meaning |
|---|---|
| Scalars and lists | IDs are UUID strings, all times ISO 8601 UTC instants, zone a separate IANA string, quantities integers. `Page<T> = {items, page, pageSize, total}`, proposed zero-based page, default 25, maximum 100. Define supported filter/sort names per operation, stable tie-break by ID. Order an agenda by start, room, ID and personal history by newest first. Fetch all pages applicable to the selected day for the timetable. |
| User and access | `CurrentUser {id, displayName, email, role, active}`. Admin account writes permit displayName, email, role, active and an initial password for creation. Password is write-only. Selector `{id, displayName}` suffices for eligible staff. Action descriptors on authenticated detail carry action, enabled and optional reason code. Distinguish UI hints from a fresh decision on submit. |
| Event and session | `EventSummary {id,title,type,timezone,startsAt,endsAt,status,venues[]}`. Detail adds description, capacity and event windows. Owner detail adds confirmed count, allowed actions and editable fields. Public agenda exposes session id, title, description, mode, status, times, room/venue, public speaker names and capacity or informational availability as applicable. Owner session detail adds IDs, draft nullability, reservation windows, assigned speakers, confirmed count, edit restrictions and allowed actions. |
| Facilities and speakers | Venue has id, name, address and active. Room has id, immutable venueId, name, positive capacity and active. Speaker editor has id, name, bio, optional contact email and active. Public speaker projection omits contact email. |
| Participation | `MyRegistration {id,eventId,eventSummary,status,registeredAt,cancelledAt,code,attendance,allowedActions}` on owner detail, with code omitted/disabled for historical display. `MyReservation {id,registrationId,eventId,sessionId,sessionTitle,status,reservedAt,cancelledAt,attendance,allowedActions}`. Use CONFIRMED/CANCELLED independently on each record. `attendance` is null or includes the immutable checkedInAt. Staff rows contain only the identity and status needed for lookup. |
| Check-in and reports | `CheckInResult {outcome: RECORDED or EXISTING, checkedInAt, registrationId, reservationId?}`, plus a permitted display name if needed at the desk. Event report has eventId, confirmed, cancelled, checkedIn, rate and session rows. Reserved rows carry corresponding counts, capacity and nullable rate (fraction). OPEN rows carry capacity and null admission/attendance metrics. |
| Agenda and notices | Agenda entry embeds session display fields plus independent `reserved`, `bookmarked` and availability. Notice carries id, type, eventId, optional sessionId, message, createdAt and nullable readAt. Context links resolve through current access. |
| Failure | `{code, message, fieldErrors?}`, proposed fieldErrors as a map from wire field to an array of messages. Map a known code to a corrective action. Render a safe fallback for an unknown code. Where authorized, include narrowly typed conflict detail such as resource and occupied interval. Agree the optional detail schema before use. |

For example, the schedule hook needs the operation signature `scheduleSession(eventId, sessionId, ScheduleInput) → SavedSession`. Both adapters expose that signature and the same typed failure. A successful save returns the new room and times. A ROOM_CONFLICT leaves the saved projection intact. Likewise, `checkInSession(eventId, sessionId, {code}) → CheckInResult` returns the same timestamp on a valid repeat. These signatures describe the client boundary. The HTTP adapter alone translates them into paths, methods and headers.

Routes below abbreviate `O = /organizer/events/{eid}`, `S = O/sessions/{sid}`, `X = /operations/events/{eid}` and `R = /me/registrations/{rid}`. Braces identify an actual resource. Collection reads take bounded filters/pagination where applicable. A create returns 201 with the created projection or agreed resource ID, a read/update/action 200, logout and bookmark deletion 204. Check-in is an action returning its outcome for both first and repeat. Never supply an actor ID in a command.

| Screens | Reads, commands and inputs | Access and returned projection |
|---|---|---|
| S01–02 | GET `/auth/csrf`, POST `/auth/login` with email/password, GET `/auth/me`, POST `/auth/logout`. GET/POST `/users`, PATCH `/users/{uid}` with changed editable fields. | Propose login 200 CurrentUser, logout 204, anonymous me 401. Admin only for users. Provide admin detail on GET by ID for direct editing. |
| S03–04, S10 | GET/POST `/organizer/events`, GET/PATCH `O`. Create with all fields in S03, PATCH permitted changes. POST `O/publish`, `O/cancel`, `O/start`, `O/complete` with empty body. GET `O/report`. | Active organizer creates. Lists filter by owner. Detail/actions/report verify ownership. Return updated state or fetch the new detail by ID. |
| S05–07 | GET/POST `/venues`, `/rooms`, `/speakers` and GET/PATCH item detail per collection. GET/POST `O/sessions`, GET/PATCH `S`. PUT `S/schedule` with roomId, startsAt, endsAt and mode-appropriate window fields. PUT `S/speakers` with speakerIds (empty clears). POST `S/cancel`. | Organizer accesses shared resource catalogue, owner manages event sessions. Include current speaker assignments in owner session detail. Suggest active/venue filters on resource selectors. Preserve existing frozen windows when sending unchanged values. |
| S08–09 | GET/PUT `O/staff`, PUT with staffIds (empty clears). Propose GET `O/staff/eligible` with search/page. GET `X/registrations`, GET `X/sessions/{sid}/reservations` with search, status, attendance and page. | Owner replaces assignments and reads the narrow eligible list. Both owner and assigned staff can search the two participant lists. Filter by event/session in the service before paginating. |
| S11–12 | GET `/events`, `/events/{eid}`, `/events/{eid}/agenda` (day/room/mode). Propose a separate GET `/me/events/{eid}/participation` with selected day for viewer-specific registration, session actions and related active IDs. | Public projections contain no codes, participant lists, contacts or drafts. The attendee’s private projection can express “Register for this event first” or “Already reserved”. Cache it under the attendee’s identity. |
| S12–13 | POST `/events/{eid}/registrations` and `/events/{eid}/sessions/{sid}/reservations` with empty body. GET `/me/registrations` and `R`. GET `/me/reservations` with optional registrationId/eventId filter. POST `R/cancel` and `/me/reservations/{reservationId}/cancel`. | Active attendee for creation, current owner for personal reads and cancellations. Return created registration with code or created reservation with ID. History detail supplies event context even when public detail is unavailable. |
| S14–16 | GET `/operations/events`, GET `X` for assigned event, sessions and windows. POST `X/check-ins` or `X/sessions/{sid}/check-ins`, body `{code}`. S09 supplies the attendance lists. | Currently assigned active staff only for desk list/detail and writes. Resolve both attendance paths from the same opaque event registration code. |
| S17–18 | GET `/me/agenda?eventId=…`, PUT/DELETE `R/bookmarks/{sid}` with empty body. GET `/me/notifications`, PATCH `/me/notifications/{id}` with proposed `{read:true}`. | Owner only. A second mark-read retains the original read time. Include these routes in navigation only when the feature works through the selected adapter. |

**Session and errors.** The HTTP adapter uses same-origin cookies and a development proxy. Before login, obtain a CSRF token via GET. Keep the token in memory and send it in the agreed header on unsafe methods, including login/logout. Refresh after login/logout. The session cookie is server-managed, HttpOnly, uses SameSite and secure transport in production. On CSRF rejection, re-bootstrap and let the user resubmit. Re-resolve current identity if authorization changed. Never expose passwords, hashes, session cookies or codes in diagnostic output.

| Status or condition | Proposed client contract and recovery |
|---|---|
| 400 / 422 | Malformed shape / semantically invalid field such as dates, capacity or IANA zone. Attach field errors and retain input. |
| 401 / 403 / 404 | 401 prompts sign-in. 403 handles wrong role, FORBIDDEN or a distinct CSRF failure. Use 404 for absent, privately scoped out or publicly hidden resources to avoid disclosing existence. Remove cached protected detail and offer a safe parent route. |
| 409 capacity, duplicate or window | EVENT_FULL, SESSION_FULL, ALREADY_REGISTERED, ALREADY_RESERVED, REGISTRATION_CLOSED, CHECK_IN_WINDOW_CLOSED. Refresh relevant count/status. For duplicates link to the existing owned record. |
| 409 scheduling, eligibility or state | ROOM_CONFLICT, SPEAKER_CONFLICT, PERSONAL_SCHEDULE_CONFLICT, NOT_ELIGIBLE, INVALID_STATE, ACTIVE_REFERENCES, LAST_ADMIN. Show the permitted next action or the blocking dependency. Map closed reservation windows, invalid code/linkage, cancellation deadline and missing event attendance to agreed specific reasons in P0. |
| Connectivity, timeout, 5xx or unreadable response | Keep read and write recovery distinct. Offer Retry for reads and reconciliation for writes. Never display a technical stack trace or a success indicator for an unconfirmed write. |

## 6. Stateful mock adapter and demonstration

### One simulated event system

Implement the mock inside the frontend’s explicit demo/test build. It implements the same asynchronous operations, input decoding, role checks, typed errors, pagination and output shapes as HTTP. Display “Demo data” and the reference time in the demo shell. The integrated build selects HTTP and excludes mock credentials, reset controls and fixtures.

- Keep a single versioned, same-origin IndexedDB database for all demo tabs in the same browser profile. Store users, events, sessions, resources, assignments, registrations, reservations, attendance and enabled bookmark/notice records by ID. Model session identity separately per demo tab to allow two roles on screen. Re-read the account/role and resource scope on every protected operation. Private browsing profiles have separate mock data. Use isolated browser sessions with the same Java server for the integrated demo.
- Run each simulated mutation in one read/write transaction spanning all affected stores, including shared revision metadata. After admission to the transaction, read current facts, capture the injected fixture clock once, check eligibility, apply all changes and commit. Include cascades and enabled notices. Any rejection or injected pre-commit failure aborts the whole mutation. Two tabs competing for one place must observe one winner. Do not derive counts from cached component state.
- Derive each projection from the committed records. Public browse filters by event lifecycle. Owner schedule includes drafts. Staff lists use current assignments. My reservations join to the owning registration. Reports count confirmed, cancelled and attendance separately. Apply filtering before sorting and pagination. This is also where privacy omissions can be tested.
- Notify other tabs of a committed revision with a same-origin change signal carrying no personal data. Re-query through the adapter. Refresh/focus also rechecks the revision. Offer controlled latency, a read failure, pre-commit failure and lost-response-after-commit through the test harness for reproducible state testing.
- A demo-only “Reset demo” confirmation replaces the whole fixture in one transaction, including clock, IDs/code generator state, histories and optional notices. Increment a reset generation, invalidate demo sessions/CSRF state, drop caches and send open tabs back to sign-in. Reject pending work from a previous generation. After reset, the same script produces the same business IDs, codes, timestamps, counts and order. A page reload alone preserves the demo run.

### Seed manifest

Freeze the scenario clock at **1 Dec 2026, 10:10 in Asia/Ho_Chi_Minh (03:10 UTC)**. All times below use that event zone. Give seed records fixed UUIDs behind readable fixture names. Generate opaque demo-only codes deterministically from fixture state. Supply the named local logins in the demo setup notes with a clearly labeled development-only password, e.g. `EcmsDemo-26!`. Newly created demo accounts must also be able to sign in during the same run. Use fictitious people and addresses under `example.test`.

| Fixture | Initial facts and purpose |
|---|---|
| Accounts | `admin@example.test` (sole active admin), `lan@example.test` (organizer of the two demo events), `minh@example.test` (other organizer), `desk@example.test` (assigned to the live event), `relief@example.test` (unassigned staff). `mai@example.test`, `bao@example.test` and `anh@example.test` are attendees. Speaker profiles Linh and Quang have no login. |
| Rooms and allocations | Riverside venue has Main Hall (80) and Lab B (24). Annex has Studio C (16). Minh owns a private draft event with a scheduled allocation in Lab B on 3 Dec, 09:30–10:00. The overlap can block Lan without exposing Minh’s event. |
| Future planning event | “Community Data Forum”, DRAFT, 3 Dec 09:00–16:00, capacity 2. Registration 28 Nov 09:00 to 3 Dec 08:00, cancellation deadline 3 Dec 08:30. Opening forum is scheduled 09:00–10:00 in Main Hall, OPEN cap 60. Data Studio is scheduled 10:15–11:15 in Studio C, reserved cap 2, Quang assigned. SQL Lab is an unscheduled reserved draft, cap 1. Both reserved windows open 28 Nov 09:00, closing at their respective session starts once scheduled. No registrations. |
| Live event | “Design Practice Day”, ONGOING, 1 Dec 09:00–15:00. Main Hall hosts an OPEN session and Lab B hosts “Design Review”, reserved, 10:30–11:30, cap 2. Seed three confirmed registrations (Mai, Bao, Anh), one older cancelled registration for Bao, and two confirmed Design Review reservations (Mai, Bao). Bao has event attendance only. Assign desk to this event. Event and reserved-session check-in windows are both open at the fixture instant. |
| Boundary and history fixtures | A completed event with no confirmed registrations exercises the null rate and empty report. A previously published cancelled event appears in its prior attendee’s registration history. Add test-only fixture variants for closed windows, a first public session with reservation history but no active bookings, and a stale PUBLISHED event past end. |

### Rehearsal script and expected evidence

| Step | Action | Observable result |
|---|---|---|
| 1 · Admin | Sign in as admin, try to demote the last ADMIN. Create a new STAFF account, then sign in with it. | Last-admin change is rejected. The new staff member sees an empty assigned-event list. |
| 2 · Organizer | Lan attempts to publish Community Data Forum, then tries SQL Lab in Lab B at 09:45. Place it at 10:00–11:00 instead, assign Linh, then also try Linh at Data Studio. Publish with the valid assignments. | Publication initially links to the draft. Room overlap rejects 09:45, adjacency permits 10:00. Linh’s parallel assignment rejects without removing Quang. Both parallel sessions are readable. Publish makes the event visible on public browse in another tab. |
| 3 · Attendees | Mai registers and reserves the single SQL Lab place, then attempts the overlapping Data Studio. Bao registers, tries the full SQL Lab and reserves Data Studio. Anh tries to register. | Two codes, two event places used. Mai sees her reservation and overlap rejection. Bao sees session full. Anh sees event full. The OPEN session offers open access. If FR-16 is enabled, independently bookmark Data Studio for Mai despite the overlap. |
| 4 · Cancellation | Bao cancels the future event registration, inspects history and re-registers. In the contract rehearsal submit the original cancellation again before re-registration. | First cancel frees the Data Studio place and one event place. Repeat causes no new effect. Re-registration restores the event count to 2 with a fresh ID/code, one cancelled history row, no inherited reservation or bookmark. With FR-22 enabled, verify only intended recipients and one notice per configured effect. |
| 5 · Staff | At Design Practice Day, use Mai’s **live-event** code from her own registration detail. Try Design Review before event check-in. Record event attendance, then session attendance and repeat the session submission. | First attempt directs staff to event check-in. Two distinct attendance rows follow. Repeat returns the original time. A code from Community Data Forum or a removed/unassigned staff account cannot admit anyone. |
| 6 · Report and reset | Lan refreshes the live report. Remove desk from that event and refresh the desk. Reset and repeat the first reads. | Event shows 3 confirmed, 1 cancelled, 2 checked in (2/3). Design Review shows 2 confirmed, 1 checked in (1/2). OPEN session attendance reads N/A. Desk loses access. Reset restores 1/3 event attendance and 0/2 reserved-session attendance, plus the unpublished future event. |

If an up-to-date screen already explains that an event or session is full, demonstrate that state directly. To demonstrate rejection after the attendee saw a free place, keep the first attendee’s page open while another takes the final place, then submit from the stale page in the browser test. Both paths must converge on the same capacity and registration history.

## 7. Requirements, use cases and acceptance

Read each row from requirement to screen, operation (§5) and acceptance, or from a screen ID back to its governing requirement. All rows are **planned**. M = Must, S = Should, D = deferred Could. BR references use the master’s published groups and the narrower associations in the API/test inventory. Individual BR wording still needs canonical P0 closure. Named goals without UC numbers come from the overall use-case diagram and the master’s additional use cases.

| Requirement | Priority · use case / rule basis | Screen and frontend feature | Planned acceptance |
|---|---|---|---|
| FR-01 | M · Login/logout, addendum §4 | S01 and all shells, current-user guard | TC01 valid/invalid login, expired session 401, wrong role 403, private views cleared on logout and role loss. |
| FR-02 | M · Manage accounts/roles, §4 | S02 account editor | TC02 create/edit/deactivate, normalized duplicate email, last-admin guard and active dependency reason. |
| FR-03 | M · Manage facilities, BR-07–14 | S06 venue/room editors, S05 selectors | TC03 invalid capacity, inactive venue, active rooms and running/future allocations prevent invalid edits. |
| FR-04 | M · Manage speakers, BR-07–14 | S07 profiles, S05 selectors | TC04 profile edits appear in the selector and allocations block speaker deactivation. |
| FR-05 | M · UC-01, BR-01/06 | S03–04 event forms | TC05 create draft, reject bad dates/windows, invalidating a scheduled session, another owner and capacity below confirmed count. |
| FR-06 | M · UC-02, BR-07–14, addendum §3 | S05 draft and mode editor | TC06 new post-publish draft stays private, becomes public on valid schedule, mode frozen at first public appearance. |
| FR-07 | M · UC-02, BR-07–14 | S05 room timetable and schedule command | TC07 interval/room capacity and cross-event clash rejection, adjacency acceptance, booked time change blocked, old slot retained. |
| FR-08 | M · UC-03, BR-09/11/13/14 | S05 speaker replacement | TC08 active speakers only, overlapping assignment rejects the whole replacement, empty list clears it. |
| FR-09 | M · UC-04, BR-02/03/06 | S04 publish, S11–12 visibility | TC09 blocked draft stays private, valid publication immediately discoverable on the next public read. |
| FR-10 | M · Cancel event/session, BR-01–06, 21–28 | S04–05 cancellation and S13 history | TC10 cascade and historical status, overdue draft cancellation, started/terminal denials, replacement carries no bookings. |
| FR-11 | M · Browse events/agenda, addendum §3 | S11–12 public catalogue and agenda | TC11 public lifecycle filters, time-ordered parallel sessions, no draft sessions or private data. |
| FR-12 | M · UC-05, BR-15–18 | S12 register, S13 own code | TC12 confirmed entry and code, duplicate/full/closed rejection, new ID/code after valid re-registration. |
| FR-13 | M · UC-07, BR-19/20 | S13 cancel parent and inspect history | TC13 cancel children and release counts together, repeat safe, deadline/attendance guard, failed write leaves prior view intact. |
| FR-14 | M · UC-06, BR-21–28 | S12 reserve, S13 reservations | TC14 require same-event parent, reject OPEN/full/overlap/duplicate and allow eligible future sessions during ONGOING events. |
| FR-15 | M · Cancel reservation, BR-21–28 | S12–13 cancel booking | TC15 released seat, safe repeat, new reservation ID on rebooking, reject first cancel after start or session check-in. |
| FR-16 | S · Personal agenda, BR-21–28, addendum §3 | S12 bookmark, S17 merged agenda | TC16 one row with both sources, overlapping bookmarks allowed, cancelling reservation preserves independent bookmark, new parent inherits none. |
| FR-17 | M · View participant lists, §4/§7 | S09, S14–16 lookup and lists | TC17 search/page scoped to correct event/session, owner/assigned staff only, display attendance separately. |
| FR-18 | M · Event check-in, BR-29–34 | S15 event desk | TC18 authorized code and window create one event attendance, repeat returns original even after close, stale assignment/wrong event reject. |
| FR-19 | M · UC-08, BR-29–34 | S16 reserved desk | TC19 prior event attendance and confirmed same-session reservation, correct window and linkage, one immutable attendance. |
| FR-20 | M · Start/complete and report, BR-01–06, addendum §3 | S04 lifecycle, S10 report | TC20 missed-start recovery, exact event/session counts, null rate when zero confirmed, OPEN N/A. |
| FR-21 | D · Event waiting list | No release screen, command or seed | Deferred in the source inventory. A full event ends in a clear rejection. |
| FR-22 | S · View notifications, addendum §3–5 | S18 inbox, S12–13 destinations | TC22 confirmation/cancellation/change recipients, owner-only read, stable read timestamp, no duplicate notice on repeat. |
| FR-23 | M · Assign/remove staff, §4/§6 | S08 picker, S14 assigned list | TC23 atomic replacement, active staff only, removed staff immediately denied on next read/write. |

For UC-01 through UC-08 use the correspondingly numbered **SSD** for the actor/system interaction and **SD** for internal Java design. Map AD-01 → UC-02 schedule, AD-02 → UC-05 register, AD-03 → UC-06 reserve, AD-04 → UC-07 cancel registration and AD-05 → UC-08 reserved check-in. The overview links lifecycle actions to the event-state diagram. Registration detail links parent/child statuses to the participation-state diagram. Use the conceptual and logical ERDs to explain the difference between booking and attendance, and the planning/participation design classes to trace effects into the Java design. Capture alternate and exception flows alongside the happy path in each detailed UC. The draft diagrams require review against the addendum before using them as final figures.

### Verification strategy

| Layer and timing | What to exercise | Evidence and pass condition |
|---|---|---|
| Strict build, pure functions and components · P1 onward | Typecheck/lint/build. Test date conversion and half-open adjacency, nullable rates, admission labels, filters, form retention, keyboard dialogs, all query states and retry/reconciliation behavior. Check the 320 px attendee agenda and code desk as well as the desktop timetable. | Record exact commands, fixture, expected/actual result and failures. Any type error, invalid mode action, inaccessible essential action or silent write failure blocks the affected screen. |
| Adapter contract suite · each slice | Drive identical operation fixtures against mock and later HTTP with a resettable dataset/clock. Assert status, error code, JSON shape, omissions for each audience, sorting, paging, empty/nulls and returned IDs. Exercise both ends of registration/reservation/check-in windows, deadlines, event end, scope mismatches and check-in/cancellation repeats. | Deterministic mock pass supports the UI rehearsal. HTTP must independently pass the contract before the integrated acceptance is recorded. |
| Multi-role browser journeys · P1–P7 | Run the §6 script, direct links, back/refresh/logout, stale role/unassignment, hidden draft and cancelled history, zero-denominator versus zero attendance, pending/double-submit, declined or ambiguous mutation. At P7 test FR-16 and enabled FR-22 independently. | Named scenario evidence with TC IDs, adapter, seed, screenshots and accessible names. Verify counts through another authorized identity’s screen. Run the Must suite on real HTTP at P6. |
| Integrity and authorization integration · dependency on Java verification | IT01–05 final-place races, personal overlap, room/speaker contention. IT06–11 cancellation/check-in races, rollback and resource/user dependencies. IT12 restart. IT13–17 last-admin/stale auth, public-session changes, allocation swaps, cancellation and post-write rollback. IT18–22 time boundaries, scope, running resources, re-registration and public privacy. | UI checks the resulting projections and recovery. Java/PostgreSQL tests with independent connections supply concurrency, durability, authorization and transaction evidence. Simulated serialization or an injected mock failure cannot establish those properties. |
| Usability, access and performance · P6/P8 | Walk each role through the primary task without instructions, recover from a schedule conflict, run a keyboard and screen-reader pass, contrast/zoom/phone checks. Measure NFR-01 on the integrated system for typical operations with 20 concurrent users. | Record observations, device/viewport, assistive technology, fixes, hardware, workload and sample p95. Baseline target p95 < 1 s in the documented local test. Mock latency is a fixture. |

NFR-02/03 depend on server authorization and password handling. NFR-04/05 require actual consistency and restart evidence. The screen walkthrough covers NFR-06. Keep NFR-07’s framework-independence evidence in the Java architecture checks and review admission branches for NFR-08. Link NFR-09 to automated results, NFR-10 to reproducible local setup, and NFR-11 to the corrected single-instance server-session deployment. No performance result or pass status has been established by this plan.

## 8. Decisions, unresolved contracts and delivery gates

| Source discrepancy or gap | Planning disposition | Closure evidence before the affected feature |
|---|---|---|
| Master freezes session mode at event publication, older wireframe treats agenda as wholly optional, demo prose calls duplicate check-in a rejection. | Use first **public appearance of that session** for mode freeze. Expose active reservations during Must and add explicit bookmarks in FR-16. A valid repeat check-in returns existing attendance. | Update the canonical UC/BR text, screen specs, state/sequence figures and TC06/16/18/19 together, retaining original sources. |
| Inventory omits staff discovery/detail, owner reservation discovery, assignment reads and direct editor reads. Admin-only users list cannot supply an organizer’s eligible-staff picker. | Use the assigned staff GETs, filtered personal reservation list, explicit staff assignment read, speaker IDs on owner session detail, narrow eligible-staff lookup and resource details in §5. Keep private participant state on an authenticated projection. | Agree field sets and access boundaries in P0 OpenAPI. Verify direct-entry forms, formerly published history, safe conflict detail, and an attendee with no prior registration. |
| Route list lacks exact bodies, status/reason combinations, list defaults, capabilities and CSRF exchange. Post-publication editability beyond documented fields is incomplete. | §5 gives proposed shapes. Define allowed and editable fields by state, which account fields can be edited, HTTP error precedence and how a room-only change preserves a booked time/window. Expose only explicitly supported edits in the form. | Freeze examples for success/error/closed/duplicate and inaccessible IDs, cookie/CSRF bootstrap and rotation. Compare both adapters with the same fixtures. |
| Addendum permits safe repeats after close. Organizer cancellation before start can intersect the 30-minute early check-in window. | Keep immutable attendance and historical cancellation visible. Use the prescribed report numerator/denominator and null rule. Avoid changing cascades, capping a rate, or synthesizing attendance from status. | Include a pre-start cancellation after early check-in in P0 examples. Settle presentation of the surviving attendance and authorized repeat response with the contract owners if ambiguous. |
| FR-22 says “significant schedule changes” without an exhaustive trigger/recipient matrix. | Keep the opt-in feature gated. Before implementation, specify which approved time/room/cancellation changes notify which affected registration/reservation owners, payload, history link, and deduplication on retry. | Record the matrix, transaction expectations and TC22 examples. Ship the optional inbox only after these are verified. |
| Text wireframes and grouped BRs do not close detailed design. The draft Chen, state and sequence sources contain documented omissions. A prototype adapter alone cannot satisfy the execution contract. | Treat this plan as UI input to P0. Retain full service-side business ownership. Use the same frontend against Java for P6 and the live integrated walkthrough. | Canonical individual BRs, eight detailed UCs, synchronized diagrams/render review, wireframes, contracts, data dictionary and traceability at the relevant milestone. Record decisions that alter wire names or projections in the project change log. |

| Milestone | Frontend work and exit |
|---|---|
| P0 · contract and design closure | Agree screen routes, role matrix, wire contracts, event-zone examples, seed and mock/HTTP parity cases. Prepare referenced wireframes for admin, workspace/schedule, public detail, participation, staff desk and report. Pin tool versions during foundation setup. Close affected P0 spec/model gates before business coding. |
| P1 · identity | Implement session, CSRF, role shells and accounts. Exit with TC01/02 and evidence for stale-session handling. |
| P2 · planning | Implement owner event/resource/session editors, staff selection and read scopes. Exit with usable deep links, form rejection paths and TC03–06/23 coverage for this slice. |
| P3 · scheduling and lifecycle | Deliver room/day timetable, speaker assignment, conflict handling, publication, cancellation and start/complete controls. Verify scope and precise times against the published examples. |
| P4 · participation | Deliver public agenda, personal code and reservations, cancellation and history. Rehearse the publication → registration → reservation → cancellation sequence in the shared demo state. |
| P5 · operations and reporting | Deliver assigned desks, participant lists, check-in and report projections. Confirm one immutable attendance on repeat and exact report changes across roles. |
| P6 · full Must integration | Route all 20 Must flows to real Java HTTP, run browser and contract suites, verify accessibility/responsive layouts and gather Java/PostgreSQL evidence. Unverified Musts remain open. |
| P7 · personal tools | Deliver FR-16 after Must verification. Include FR-22 if agreed and tested. Report the two outcomes separately. |
| P8 · report and presentation | Regression, performance measurement, final screenshots/diagram synchronization and scripted rehearsal against Java. For each milestone record completed/in progress/blocked/deferred, exact test results, fixture and outstanding gaps in the project progress/traceability records. |

**Academic handoff.** The written report is marked independently (30%). Pair a labeled wireframe or final screenshot with the route, actor, FR/UC, governing rule and test evidence. Show parallel rooms before/after conflict correction, the owner’s code versus a reservation, the two desk results, and counts before/after attendance. For the live component (70%), rehearse the UI flow and separately demonstrate the running Java functions against PostgreSQL, with a reproducible reset and offline-ready setup. For review questions, each presenter should be able to follow one action from screen to API, rule, rejection and observable result. Record actual contributions for the signed appendix. The AS-IS survey evidence, complete report, rendered diagrams, real screenshots and executed test results remain outstanding in the supplied baseline.
