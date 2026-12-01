const fs = require("node:fs");
const { request } = require("../../frontend/node_modules/@playwright/test");
(async () => {
  const context = await request.newContext({ baseURL: process.env.ECMS_WEB_ORIGIN ?? "http://127.0.0.1:5173" });
  const csrf = await (await context.get("/api/v1/auth/csrf")).json();
  const login = await context.post("/api/v1/auth/login", { data: { email: "lan@example.test", password: "EcmsDemo-26!" }, headers: { [csrf.headerName]: csrf.token } });
  if (!login.ok()) throw Error("Snapshot login failed");
  const data = {};
  for (const path of ["/organizer/events", "/organizer/events/00000000-0000-4000-8000-000000000102/report", "/operations/events/00000000-0000-4000-8000-000000000102/participants"]) {
    const response = await context.get("/api/v1" + path);
    if (!response.ok()) throw Error("Snapshot read failed");
    data[path] = await response.json();
  }
  const filename = "target/restart-snapshot.json";
  if (process.argv[2] === "before") fs.writeFileSync(filename, JSON.stringify(data));
  else {
    const assert = require("node:assert/strict");
    assert.deepEqual(data, JSON.parse(fs.readFileSync(filename, "utf8")));
    console.log("Post-restart events, participation history, attendance timestamps and report match.");
  }
  await context.dispose();
})().catch(error => { console.error(error.message); process.exitCode = 1; });
