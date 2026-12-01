# API & verification traceability
All routes relative to `/api/v1`. Mutating requests use authenticated principal (not client-supplied actor ID). POST state transitions are explicit actions. No payment or waiting-list endpoints in first release. API list/detail routes return DTOs; UUID IDs; server Clock. This is contract planning, not an OpenAPI spec or executed tests.

| FR | Endpoints | Acceptance test IDs |
|---|---|---|
| 01 | POST /auth/login; POST /auth/logout; GET /auth/me | TC01 login success/failure; protected route anonymous 401; wrong role 403; deactivated account rejected |
| 02 | GET/POST /users; PATCH /users/{id} | TC02 admin creates role/account; duplicate email rejected; active references and last admin protected |
| 03 | GET/POST /venues; PATCH /venues/{id}; GET/POST /rooms; PATCH /rooms/{id} | TC03 positive capacity; deactivate or shrink room with incompatible future allocation rejected; venue cannot deactivate while active rooms remain |
| 04 | GET/POST /speakers; PATCH /speakers/{id} | TC04 speaker profile CRUD; active future assignments prevent deactivation |
| 05 | GET/POST /organizer/events; GET/PATCH /organizer/events/{id} | TC05 draft creation; invalid dates/windows; other owner denied; capacity not below confirmed count |
| 06 | GET/POST /organizer/events/{id}/sessions; PATCH /organizer/events/{id}/sessions/{sid} | TC06 create draft session; admission mode frozen after event publication; valid capacity |
| 07 | PUT /organizer/events/{id}/sessions/{sid}/schedule | TC07 valid schedule; outside event, insufficient room, overlap cross-event, adjacency accepted; booked reserved session reschedule rejected |
| 08 | PUT /organizer/events/{id}/sessions/{sid}/speakers | TC08 replace speaker assignments atomically; inactive speaker or overlapping assignment rejected |
| 09 | POST /organizer/events/{id}/publish | TC09 valid publish; missing/non-scheduled session or bad windows rejected |
| 10 | POST /organizer/events/{id}/cancel; POST /organizer/events/{id}/sessions/{sid}/cancel | TC10 cancellation cascades; preserve historical rows; reject started/terminal invalid transitions |
| 11 | GET /events; GET /events/{id}; GET /events/{id}/agenda | TC11 drafts private; published public; cancelled items labeled where appropriate; ordered agenda |
| 12 | POST /events/{id}/registrations; GET /me/registrations; GET /me/registrations/{rid} | TC12 success; full, closed, duplicate; return code; new registration after valid cancellation |
| 13 | POST /me/registrations/{rid}/cancel | TC13 cascade reservation cancellation; reject after deadline/check-in; rollback on injected failure |
| 14 | POST /events/{id}/sessions/{sid}/reservations | TC14 confirmed parent required; reject open/full/duplicate/cross-event/overlap; ongoing event before session starts accepted |
| 15 | POST /me/reservations/{rid}/cancel | TC15 release seat; repeat no additional effect; started or attended session rejected |
| 16 | GET /me/agenda?eventId=...; PUT/DELETE /me/registrations/{rid}/bookmarks/{sid} | TC16 independent bookmark no capacity effect; automatic reserved entries; cancellation removes automatic membership only (Should) |
| 17 | GET /operations/events/{id}/registrations; GET /operations/events/{id}/sessions/{sid}/reservations | TC17 search and filter; owner and assigned staff only; no PII for unrelated actors |
| 18 | POST /operations/events/{id}/check-ins | TC18 valid code and window; wrong event, cancelled registration, unassigned staff denied; repeat returns existing record |
| 19 | POST /operations/events/{id}/sessions/{sid}/check-ins | TC19 valid reservation + event attendance; invalid session, no parent attendance, out-of-window denied; repeat returns existing record |
| 20 | POST /organizer/events/{id}/start; POST /organizer/events/{id}/complete; GET /organizer/events/{id}/report | TC20 guarded transitions incl missed-start completion; exact confirmed/cancelled/checked-in counts and rates (zero denominator -> null/NA) |
| 21 | Deferred | Not release scope |
| 22 | GET /me/notifications; PATCH /me/notifications/{id} | TC22 appropriate recipients; read status; no cross-user access (Should) |
| 23 | PUT /organizer/events/{id}/staff | TC23 assign active STAFF users only; replace list atomically; removed staff loses access |

Request examples: create event includes title, description, type, timezone, startsAt, endsAt, capacity, registrationOpensAt, registrationClosesAt, cancellationDeadline; schedule includes roomId, startsAt, endsAt, reserved session windows if applicable; assign speakers/staff accepts list of user/speaker IDs; check-ins accept code (not actor ID); register/reserve derive attendee from principal. Cancellation returns updated status. Error response: { code, message, fieldErrors? }. Domain codes include EVENT_FULL, SESSION_FULL, ROOM_CONFLICT, SPEAKER_CONFLICT, PERSONAL_SCHEDULE_CONFLICT, ALREADY_REGISTERED, REGISTRATION_CLOSED, NOT_ELIGIBLE, INVALID_STATE, CHECK_IN_WINDOW_CLOSED, FORBIDDEN. No token or password hashes in responses.

## Critical integration tests
| ID | Scenario | Expected |
|---|---|---|
| IT01 | 2 concurrent registrations for final event slot | exactly 1 confirmed, count <= capacity |
| IT02 | 2 concurrent reservations for final session slot | exactly 1 confirmed |
| IT03 | same attendee concurrently reserves overlapping sessions | at most 1 confirmed |
| IT04 | 2 concurrent event schedules sharing room/time | at most 1 valid allocation |
| IT05 | cross-event concurrent speaker assignments | at most 1 conflicting assignment commits |
| IT06 | event cancellation vs registration/reservation | no active registration/reservation survives cancelled event |
| IT07 | event registration cancellation vs check-in | either cancelled with no attendance, or checked in and cancellation denied |
| IT08 | concurrent duplicate check-ins | exactly one attendance row |
| IT09 | inject failure after parent cancellation before dependent updates | entire transaction rolled back |
| IT10 | room capacity reduction/deactivation vs scheduling | no incompatible future scheduled allocation |
| IT11 | role/deactivation change vs creating active business reference | no stranded active reference |
| IT12 | restart application after commit | data and reports unchanged |

## Requirement-to-analysis and design mapping (core)
| UC | FR | BR | Models | Handler / domain | Tests |
|---|---|---|---|---|---|
| 01 Create Event | 05 | 01,06 | SSD-01, SD-01, planning class | CreateEventHandler / Event | TC05 |
| 02 Schedule Session | 06,07 | 07–14 | AD-01, SSD-02, SD-02, Chen ERD | ScheduleSessionHandler / Session, SchedulingPolicy | TC06,07, IT04,05,10 |
| 03 Assign Speaker | 08 | 09,11,13,14 | SSD-03, SD-03, planning class | AssignSpeakersHandler / Session | TC08, IT05 |
| 04 Publish Event | 09 | 02,03,06 | SSD-04, SD-04, Event state | PublishEventHandler / Event | TC09 |
| 05 Register Event | 12 | 15–18 | AD-02, SSD-05, SD-05, participation class | RegisterForEventHandler / EventRegistration | TC12, IT01,06 |
| 06 Reserve Session | 14 | 21–28 | AD-03, SSD-06, SD-06, participation class | ReserveSessionHandler / SessionReservation, AdmissionPolicy | TC14, IT02,03 |
| 07 Cancel Event Registration | 13 | 19,20 | AD-04, SSD-07, SD-07, participation class | CancelEventRegistrationHandler / EventRegistration, SessionReservation | TC13, IT07,09 |
| 08 Session Check-in | 19 | 29–34 | AD-05, SSD-08, SD-08, participation class | CheckInSessionHandler / SessionAttendance | TC19, IT08 |

All TC/IT cases are planned, not executed. NFR verification: load test NFR01 (document environment and p95); TC01/02/17/23 NFR02; hash verification NFR03; IT01–11 NFR04; IT12 NFR05; usability walkthrough NFR06; ArchUnit NFR07; strategy extension review NFR08; test report NFR09; clean compose run NFR10; architecture review NFR11.
