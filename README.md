# ECMS

The application uses the Java backend and PostgreSQL by default. The frontend runs at http://127.0.0.1:5173 and proxies /api to the backend on port 8080.

## Local startup

Install Java 21 and Node 22. From the repository root start the PostgreSQL service, then run the backend and frontend in separate terminals.

```sh
docker compose up -d db
cd backend
./mvnw verify
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

On Windows use mvnw.cmd. Tests start a disposable PostgreSQL Testcontainer when Docker is available. To test an existing disposable PostgreSQL database instead, set ECMS_TEST_DATABASE_URL before verify. Tests recreate its fixture rows.

```sh
cd frontend
npm ci
npm run dev
```

For the currently running Windows environment, PostgreSQL uses an isolated cluster under .local/postgres on port 55432 because Docker Desktop cannot start. Portable Java/Maven tools and the running artifact are under .local. The installed PostgreSQL binaries are at D:/PostgreSQL/bin. Start the existing cluster with pg_ctl using that data directory and port when resuming locally.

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

The demo profile uses 1 December 2026 at 10:10 GMT+7. Community Data Forum is a future planning/booking example. Design Practice Day supports event and reserved-session check-in. Its attendee Mai uses code EC-301-K7M. Other accounts and sample resources are fictional. Startup seeds only an empty database and preserves later changes.

Omit the demo profile to use the real UTC clock. Supply ECMS_BOOTSTRAP_EMAIL and ECMS_BOOTSTRAP_PASSWORD to provision the first administrator in an empty database. Database settings use ECMS_DATABASE_URL/USER/PASSWORD and ECMS_MIGRATION_USER/PASSWORD. The runtime role ecms_app has restricted attendance permissions; ecms owns migrations. Local development credentials in compose and application defaults are local fixtures. HTTPS deployments set ECMS_SECURE_COOKIE=true and their own database credentials.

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

FR-21 Waiting List is deferred. The implementation retains the three business modules, framework-independent core, explicit local transactions, JDBC persistence and scoped SQL query projections.
