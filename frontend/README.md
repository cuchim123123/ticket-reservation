# ECMS frontend

Run from this directory with Node 22 and npm.

```sh
npm ci
npm run dev
```

Open http://127.0.0.1:5173 and sign in with a backend demo account. Start the Java backend and PostgreSQL using the repository README. HTTP mode uses server-side cookie sessions shared by tabs. Separate browser contexts support simultaneous role demonstrations.

All seeded accounts use `EcmsDemo-26!`. Organizer `lan@example.test`, attendee `mai@example.test`, staff `desk@example.test`, administrator `admin@example.test`. Other attendees are `bao@example.test` and `anh@example.test`. Staff `relief@example.test` starts unassigned.

The reference time is fixed at 1 December 2026, 10:10 GMT+7. Schedule and publish Community Data Forum for the booking rehearsal. Use Design Practice Day for event and session check-in. Mai’s live-event code is in her registration detail. Facilitator Exchange can be started now, and Methods Retrospective exercises missed-start completion. The timetable has a chronological agenda view and a session editor.

```sh
npm run lint
npm run typecheck
npm test
npx playwright install chromium
npm run test:e2e
npm run build
```

Start the dev server before browser tests. Local test hosts with a custom Playwright installation can set PLAYWRIGHT_BROWSERS_PATH to that location.

Default API mode is HTTP. `npm run build:http` creates the integrated production build. The development proxy sends /api to 127.0.0.1:8080. A failed HTTP request surfaces its error. The integrated browser suite uses `npx playwright test --config playwright.integrated.config.ts`.

Use `npm run dev:mock` for the browser simulation. That explicit mode provides role buttons, separate tab identities, local persistence and reset controls.

To run the browser journeys against the real backend, start the demo profile with a fresh disposable database. From this directory run:

```powershell
$env:ECMS_E2E_MODE = "http"
npm run test:e2e
```

Set `ECMS_WEB_ORIGIN` to use a different frontend URL. Run the integrated API contract suite against its own fresh demo database because both suites change fixture data.
