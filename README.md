# ECMS

The application uses the Java backend and PostgreSQL by default. The frontend runs at http://127.0.0.1:5173 and proxies /api to the backend on port 8080.

## Local startup

On Windows, run the backend and frontend together from the repository root:

```powershell
.\run-dev.ps1
```

The launcher creates a local `.env` from `.env.example` on first run, builds the matching API, and starts the frontend with the corresponding proxy. Edit `.env` for local configuration. OS environment variables take precedence. If an older app is running, choose free ports with `-WebPort` and `-ApiPort`. For a separately managed PostgreSQL instance, set `ECMS_DATABASE_URL` and pass `-UseExistingDatabase`.

Install Java 21 and Node 22. From the repository root start the PostgreSQL service, then run the backend and frontend in separate terminals.

```sh
cp -n .env.example .env
docker compose up -d db
cd backend
./mvnw -Dspring-boot.run.profiles=demo spring-boot:run
```

For direct startup in Windows PowerShell, from the repository root:

```powershell
if (!(Test-Path .env)) { Copy-Item .env.example .env }
docker compose up -d db
Set-Location backend
.\mvnw.cmd "-Dspring-boot.run.profiles=demo" spring-boot:run
```

Tests start a disposable PostgreSQL Testcontainer when Docker is available. To test an existing disposable PostgreSQL database instead, set ECMS_TEST_DATABASE_URL before verify. Tests recreate its fixture rows.

```sh
cd frontend
npm ci
npm run dev
```

Compose and the backend read the same `.env`. Flyway grants use the provisioned `ecms_app` runtime role. The local migration user is `ecms`. `ECMS_DATABASE_URL` can point to a separate PostgreSQL server. Database passwords are required outside the local example. Vite reads only the proxy origin and development ports from the root configuration.

## Demo access

All demo accounts use password `EcmsDemo-26!`.

| Role | Email |
|---|---|
| Administrator | admin@example.test |
| Organizer | lan@example.test |
| Assigned staff | desk@example.test |
| Attendee | mai@example.test |
| Other attendees | bao@example.test, anh@example.test |
| Unassigned staff | relief@example.test |

Use separate browser contexts for different signed-in users. Cookies share authentication across tabs in the same context.

The `demo` profile seeds an empty database with dates relative to first startup and uses the real clock. To try the dataset alongside existing data, set `$env:COMPOSE_PROJECT_NAME = 'ecms-demo'` and `$env:ECMS_DB_PORT = '55433'` in PowerShell, then run `.\run-dev.ps1 -ApiPort 8081 -WebPort 5174`. Existing databases are preserved. Pass `-FixedDemo` or use `demo,fixed-demo` to replay the deterministic 1 December 2026 scenario.

Sign in as **mai@example.test**, open **Urban Mobility Lab**, register, and reserve **Design a Safer Crossing**. **bao@example.test** is already registered and can reserve the session immediately. **Neighborhood Walkthrough** is full and demonstrates the waitlist.

Omit both demo profiles in production. Supply `ECMS_BOOTSTRAP_EMAIL` and `ECMS_BOOTSTRAP_PASSWORD` to provision the first administrator in an empty database. The `ecms_app` runtime role has restricted attendance permissions. HTTPS deployments set `ECMS_SECURE_COOKIE=true` and supply their own database credentials.

## Verification

```sh
cd backend
./mvnw verify
cd ../frontend
npm run typecheck
npm run lint
npm test
npm run build:http
npx playwright test --config playwright.integrated.config.ts
```

The integrated browser suite expects fresh demo data. Its API assertions write and cancel fixture records. Live-response captures are validated with backend/scripts/validate-http.py after installing backend/scripts/requirements-verify.txt. The performance fixture and runner under backend/scripts use a separate disposable database and backend on port 8081.

The implementation retains the three business modules, framework-independent core, explicit local transactions, JDBC persistence and scoped SQL query projections.

### Covers, event passes and waitlists

Choose a cover when creating a draft or use **Edit event → Cover image** to preview, replace or remove it. Upload JPEG or PNG images up to 4 MiB. Flyway migration V9 stores the validated image alongside the event.

Attendees can open their QR pass from the registration confirmation or **My registrations**. Staff can type, paste or scan the same code into either check-in desk. Existing registration codes continue to work.

Eligible attendees can join full event and reserved-session waitlists and leave from the event or **My registrations**. Organizers see active counts in **Attendees**. A waitlist entry does not hold a place or grant priority. When a place opens, attendees make a regular registration or reservation.

Use **Calendar** in the organizer sidebar to view your events and sessions. Use **My Profile** in the account area to edit your name or email. Changing your email requires your current password and signs out all existing sessions.
