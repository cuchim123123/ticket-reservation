# Frontend verification

1 December 2026. Default development mode is the integrated HTTP API. The original simulation verification below is retained as phase history. Current backend and integration evidence is recorded in ../backend/PROGRESS.md.

Completed frontend coverage includes all 20 Must requirements, FR-16 personal agenda and FR-22 notifications. The four role journeys share persistent browser data and separate tab sessions. The room timetable, resource/account forms, lifecycle controls, booking/cancellation history, staff assignment/check-in and reports operate through the typed adapter.

| Check | Result |
|---|---|
| npm run typecheck | Passed with strict TypeScript and unchecked-index checks |
| npm run lint | Passed |
| npm test | 20 passed, including Mock API contracts, event-zone/interval units and HTTP transport contracts |
| npm run test:e2e | 6 browser scenarios passed in Chromium |
| npm run build | Passed, independent Mock production build |
| npm run build:http | Passed, isolated HTTP build |
| HTTP bundle scan | Demo password, account fixtures and mock database absent |
| Production browser smoke | Built Mock assets load, organizer sign-in succeeds, zero page errors |

Browser scenarios cover the complete multi-role rehearsal, normal event/resource/session creation, usable admin-created accounts, room/speaker rejection, capacity/overlap, cancellation and new codes, immutable repeated check-in, reports, personal agenda, notices, refresh/reset, lifecycle actions, cross-tab staff revocation and role denial. Axe checks passed for discovery, the schedule and mobile attendee detail. Responsive checks cover 1440, 390 and 320 CSS px, with keyboard code entry and the agenda alternative. Screenshots and retained failure traces are generated in test-results.

The simulation clock is fixed at 10:10 GMT+7 on 1 December. Contract assumptions and the notification recipient policy are recorded in CONTRACT-NOTES.md. The approved plan retains the FR/UC/screen matrix, and the contract tests retain TC references.

FR-21 remains deferred. The backend phase adds real HTTP compatibility, PostgreSQL transaction/concurrency checks and restart verification. The earlier mock-only results above cover the simulation phase.
