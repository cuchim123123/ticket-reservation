# Business rules and use cases

## Rule register

The original grouped BR ranges are expanded below with stable individual assignments. BR-35–46 name delegated refinements. The FR matrix and transaction matrix identify enforcement and test locations.

| ID | Invariant |
|---|---|
| BR-01 | Event start precedes end and its IANA zone is valid. Store UTC instants. |
| BR-02 | Publish only a complete DRAFT before start, with valid registration and cancellation windows. |
| BR-03 | Require at least one scheduled session. Every noncancelled session must have a valid allocation at first publication. |
| BR-04 | New registrations require PUBLISHED status and its time window. Terminal events reject them. |
| BR-05 | Organizer event cancellation cancels all live sessions, registrations and reservations atomically, preserving history. |
| BR-06 | Only the active owner organizer may manage the event, its programme, staff or report. |
| BR-07 | Every scheduled session fits within its event interval. |
| BR-08 | One room per scheduled session. No overlapping allocation in a shared room across events. |
| BR-09 | An assigned speaker cannot appear in overlapping scheduled sessions across events. |
| BR-10 | Session capacity is positive and bounded by the allocated room. Event capacity is an independent bound. |
| BR-11 | Intervals are half-open. Adjacent allocations are permitted and the edited session is excluded from conflict checks. |
| BR-12 | Check old and new allocation, including existing speakers, when changing time, room or speaker set. Scheduled private drafts consume resources. |
| BR-13 | New allocations require active room, venue and speakers. Speaker set may be empty. |
| BR-14 | Reject resource edits invalidating allocations with end > now. Venue deactivation requires zero active rooms. |
| BR-15 | Registration is automatic and free for an active attendee. Warn about time overlaps with the attendee’s other confirmed event registrations and allow registration to proceed. |
| BR-16 | Require event registration open ≤ now < close ≤ event start. |
| BR-17 | At most one confirmed registration per attendee per event. |
| BR-18 | Confirmed registrations including checked-in participants consume capacity. |
| BR-19 | Owner may cancel a confirmed registration strictly before the deadline and before event attendance. |
| BR-20 | Parent cancellation cancels all confirmed child reservations in one transaction. New registration uses a new ID and code. |
| BR-21 | Reserve through the attendee’s confirmed registration in the same event. |
| BR-22 | Only publicly scheduled RESERVATION_REQUIRED sessions accept bookings. |
| BR-23 | Confirmed reservations, including checked-in, cannot exceed session capacity. |
| BR-24 | At most one confirmed reservation per registration and session. |
| BR-25 | Reject reservation and session waitlist requests that overlap a confirmed reservation on any confirmed registration of the attendee. Consider scheduled sessions across events. Adjacent intervals are allowed. |
| BR-26 | Cancelling a confirmed reservation releases capacity. Require now < session start and no session attendance for owner cancellation. |
| BR-27 | Bookmarks and reservations are independent. Overlapping bookmarks allowed. Reservation cancellation removes only derived agenda membership. |
| BR-28 | Booking requires PUBLISHED/ONGOING, now before session start and open ≤ now < close ≤ session start. |
| BR-29 | Event attendance requires confirmed registration in that event and an opaque code. |
| BR-30 | At most one immutable event attendance per registration. |
| BR-31 | Reserved session attendance requires confirmed same-event reservation and prior event attendance. |
| BR-32 | At most one immutable session attendance per reservation. |
| BR-33 | First check-in requires PUBLISHED/ONGOING and [selected start − 30 min, selected end). Session must be scheduled and reserved. |
| BR-34 | Only currently assigned active STAFF can check in. Authorized repeat returns original instant after linkage verification. |
| BR-35 | Start PUBLISHED within [start,end). Complete PUBLISHED or ONGOING at/after end. Cancel DRAFT at any time or PUBLISHED before start. |
| BR-36 | A later draft remains private. Freeze mode at first public schedule and event range/zone at publication. No unscheduling. |
| BR-37 | Do not edit a started scheduled session. Active bookings freeze session time. Any history freezes reservation windows. Replacement never inherits bookings. |
| BR-38 | Protect active admin membership, current-role references and resource ownership on every protected path. |
| BR-39 | Public visibility, historical scope and code disclosure follow D08/D14. Every protected projection uses current authority. |
| BR-40 | Merge only confirmed-registration bookmarks and active reservations. Show one row per session, preserving both flags and availability. |
| BR-41 | Notifications follow the transaction trigger matrix. Mark-read preserves the first timestamp. |
| BR-42 | Reports use historical cancellation rows, immutable attendance rows and confirmed denominator. Zero denominator and OPEN metrics follow D16. |
| BR-43 | Owner retries of a completed cancellation succeed without effects. New participation after cancellation gets a fresh record. |
| BR-44 | Normalize unique account email, enforce immutable user/room-venue identity and positive capacities. Deactivation replaces operational deletion. |
| BR-45 | Registration opens before close. Cancellation deadline lies inclusively between register-open and event start, independently of register-close. |
| BR-46 | One post-lock server instant governs every temporal check and all timestamps in the command. |

## Detailed use cases

For every command, a failed attempt leaves the durable business state unchanged, including notifications and dependent records. A lost HTTP reply requires a fresh read to determine the committed outcome. “Owner” always means the current authenticated principal. The traceability matrix covers the supporting goals and their acceptance paths.

### UC-01 · Create event

**Goal and trigger.** The organizer submits a new event with its registration and cancellation windows.  
**Preconditions.** Active organizer with valid session.  
**Success postcondition.** Owned DRAFT exists with no sessions or registrations.  
**Failure postcondition.** All previously committed business records retain their values.

1. Enter event details and registration/cancellation times.
2. Verify organizer, timezone, range and positive capacity.
3. Create a draft owned by the current account.
4. Return its ID and open its private workspace.

**Alternatives.** A1: Empty description is allowed. A new event has no venue until a room is allocated.  
**Exceptions.** E1: Invalid window, timezone, type or quantity returns field errors. E2: Wrong role is forbidden.  
**Trace.** FR 05 · BR 01,06,44,45 · TC 05 · OpenAPI `createEvent` · SD-01, SSD-01.

### UC-02 · Schedule session

**Goal and trigger.** The organizer proposes a room and time for an existing session.  
**Preconditions.** Owned editable event and an existing draft or future session.  
**Success postcondition.** One valid schedule, associated notices committed.  
**Failure postcondition.** All previously committed business records retain their values.

1. Choose a room, start, end and mode-appropriate windows.
2. Check scope and time against event and existing bookings.
3. Validate available room, capacity and all assigned speakers across events.
4. Save the allocation and first-public marker when applicable.
5. Return session ID and refresh timetable.

**Alternatives.** A1: Adjacent intervals may share a room. A2: Unchanged booked time permits an eligible room move.  
**Exceptions.** E1: Overlap rejects proposal with resource-specific reason. E2: Out-of-range time, booked time change or frozen window preserves previous allocation.  
**Trace.** FR 06,07 · BR 07–14,36,37,46 · TC 06,07; IT04,05,10,15,18 · OpenAPI `scheduleSession` · SD-02, SSD-02.

### UC-03 · Replace session speakers

**Goal and trigger.** The organizer submits the complete set of speakers for one session.  
**Preconditions.** Owned editable draft or future session.  
**Success postcondition.** Entire requested set saved together.  
**Failure postcondition.** All previously committed business records retain their values.

1. Select zero or more speaker IDs.
2. Validate all are eligible.
3. For a scheduled session check proposed speakers against its interval.
4. Replace membership and notify on a changed public schedule.

**Alternatives.** A1: Empty set removes all. A2: Draft assignments allocate no time until scheduling.  
**Exceptions.** E1: Inactive, absent or conflicting member rejects the entire set. E2: Started session is closed.  
**Trace.** FR 08 · BR 09,11–14,37,41 · TC 08; IT05,16 · OpenAPI `replaceSpeakers` · SD-03, SSD-03.

### UC-04 · Publish event

**Goal and trigger.** The organizer selects Publish in the event workspace.  
**Preconditions.** Owned DRAFT.  
**Success postcondition.** Public event with fully validated initial programme.  
**Failure postcondition.** All previously committed business records retain their values.

1. Review mandatory event data and windows.
2. Validate time, noncancelled sessions and locked resources.
3. Publish event and stamp first-public times of scheduled sessions.
4. Expose public event and agenda.

**Alternatives.** A1: Cancelled drafts are excluded from the readiness count.  
**Exceptions.** E1: Zero sessions, an unscheduled session, invalid allocation or publication at start leaves event private.  
**Trace.** FR 09 · BR 02,03,06,36 · TC 09; IT15,18 · OpenAPI `publishEvent` · SD-04, SSD-04.

### UC-05 · Register for event

**Goal and trigger.** The attendee selects Register on a published event.  
**Preconditions.** Active authenticated attendee can view event.  
**Success postcondition.** One confirmed place and usable code.  
**Failure postcondition.** All previously committed business records retain their values.

1. Select event.
2. Check publication and open window.
3. Check duplicate and confirmed capacity.
4. Find other confirmed registrations whose non-cancelled events overlap.
5. Create the confirmed registration with a fresh opaque code and clear the attendee’s waits for the event.
6. Return the registration ID, private code and any advisory conflicts with event names and times. Show overlaps on the attendee’s personal calendar while both registrations are confirmed.

**Alternatives.** A1: After valid cancellation, issue new ID and code if still eligible.  
**Exceptions.** E1: Closed, duplicate or full blocks creation. E2: Persistence failure rolls back registration.

**Trace.** FR 12,16 · BR 04,15–18,43 · TC 12,16 · IT01,06,21 · OpenAPI `registerForEvent` · SD-05, SSD-05.

### UC-06 · Reserve session

**Goal and trigger.** The attendee selects Reserve for a session in the agenda.  
**Preconditions.** Active attendee with confirmed same-event registration.  
**Success postcondition.** Confirmed reservation belongs to this registration and session.  
**Failure postcondition.** All previously committed business records retain their values.

1. Select future session.
2. Check publication, mode and reservation window.
3. Check duplicate, attendee-wide personal overlap and confirmed capacity.
4. Confirm the reservation and clear the attendee’s wait for that session.
5. Expose booking in reservations and derived agenda.

**Alternatives.** A1: Ongoing event permits booking a later session. A2: Adjacent reservations are valid.  
**Exceptions.** E1: OPEN or missing parent denies admission. E2: Full, duplicate, overlapping or closed request consumes no seat. E3: Overlap returns `PERSONAL_SCHEDULE_CONFLICT` for both reservation and session waitlist requests.

**Trace.** FR 14,16,21 · BR 21–28,40 · TC 14,16,21 · IT02,03,15 · OpenAPI `reserveSession`, `joinSessionWaitlist` · SD-06, SSD-06.

### UC-07 · Cancel event registration

**Goal and trigger.** The attendee confirms cancellation of their event registration.  
**Preconditions.** Owner of the selected record.  
**Success postcondition.** No confirmed children, old code unusable, old bookmarks hidden.  
**Failure postcondition.** All previously committed business records retain their values.

1. Request cancellation.
2. Verify owner, deadline, status and attendance.
3. Cancel registration and all confirmed dependents.
4. Persist one owner notice and release places.
5. Return cancelled state with historical records retained.

**Alternatives.** A1: Already cancelled returns same state, including after deadline.  
**Exceptions.** E1: Checked-in or deadline reached rejects first cancellation. E2: Failure after a parent or child update rolls back the entire operation.  
**Trace.** FR 13 · BR 19,20,26,40,43 · TC 13; IT07,09,17,21 · OpenAPI `cancelRegistration` · SD-07, SSD-07.

### UC-08 · Check in reserved session

**Goal and trigger.** Assigned staff submit the event registration code at a selected session desk.  
**Preconditions.** Active assigned staff and selected same-event reserved session.  
**Success postcondition.** At most one attendance for the reservation.  
**Failure postcondition.** All previously committed business records retain their values.

1. Enter registration code.
2. Resolve confirmed registration, confirmed reservation and prior event attendance.
3. If new, verify session/event state and admission window.
4. Record immutable attendance with staff and server instant.
5. Return display name and outcome.

**Alternatives.** A1: Existing attendance returns original timestamp even after end, subject to current scope and valid linkage.  
**Exceptions.** E1: Missing event check-in, old code, unmatched session, closed window or revoked assignment denies a new row.  
**Trace.** FR 19 · BR 29–34,39,46 · TC 19; IT08,14,18,19 · OpenAPI `checkInSession` · SD-08, SSD-08.

### UC-09 · Check in event

**Goal and trigger.** Assigned staff submit the registration code at the event entrance.  
**Preconditions.** Active assigned staff and selected event.  
**Success postcondition.** At most one event attendance.  
**Failure postcondition.** All previously committed business records retain their values.

1. Enter opaque code.
2. Resolve confirmed registration in this event.
3. Check existing attendance then validate first-entry window.
4. Save immutable attendance and return outcome.

**Alternatives.** A1: A valid repeat returns EXISTING and original time.  
**Exceptions.** E1: Wrong event or cancelled code yields INVALID_CODE. E2: Unassigned staff cannot confirm whether code exists.  
**Trace.** FR 18 · BR 29,30,33,34 · TC 18; IT07,08,14,18 · OpenAPI `checkInEvent` · SD-09, SSD-09.

### UC-10 · Cancel event

**Goal and trigger.** The organizer confirms cancellation of the entire event.  
**Preconditions.** Current organizer owns event.  
**Success postcondition.** No live allocation or participation, attendance and history retained.  
**Failure postcondition.** All previously committed business records retain their values.

1. Verify lifecycle and time.
2. Identify currently confirmed recipients.
3. Cancel event, all live sessions and active participation.
4. Commit notices and release allocations together.

**Alternatives.** A1: Overdue DRAFT may be cancelled. A2: Repeat is an unchanged success.  
**Exceptions.** E1: Ongoing, completed or started published event rejects cancellation. E2: Any failed dependent write restores all rows.  
**Trace.** FR 10,22 · BR 05,06,35,41,43 · TC 10,22; IT06,16,17 · OpenAPI `cancelEvent` · SD-10, SSD-10.

### UC-11 · Cancel session

**Goal and trigger.** The organizer confirms cancellation of one session.  
**Preconditions.** Current organizer owns event and session.  
**Success postcondition.** Event registration remains active, session releases allocation.  
**Failure postcondition.** All previously committed business records retain their values.

1. Check parent scope and future/draft lifecycle.
2. Capture affected recipients and cancel session.
3. Cancel confirmed session reservations and issue notices.
4. Retain historical associations and attendance.

**Alternatives.** A1: Repeating cancellation returns unchanged state. A2: Replacement starts with no reservations.  
**Exceptions.** E1: Started session cannot be cancelled individually. E2: Persistence failure restores schedule and reservations.  
**Trace.** FR 10,22 · BR 05,06,26,36,37,41 · TC 10,22; IT15–17 · OpenAPI `cancelSession` · SD-11, SSD-11.
