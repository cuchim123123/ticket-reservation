const fs = require("node:fs");
const os = require("node:os");
const { performance } = require("node:perf_hooks");
const base = process.env.ECMS_PERF_URL || "http://127.0.0.1:8081/api/v1";
const warmupMs = Number(process.env.ECMS_PERF_WARMUP_MS || 60000);
const durationMs = Number(process.env.ECMS_PERF_DURATION_MS || 300000);
const eventId = "30000000-0000-4000-8000-000000000001";
const sessions = [];
const measurements = {};
const failures = {};
const pause = ms => new Promise(resolve => setTimeout(resolve, ms));
async function authenticate(email) {
  const response = await fetch(base + "/auth/csrf");
  let cookie = response.headers.get("set-cookie").split(";")[0];
  const csrf = await response.json();
  const login = await fetch(base + "/auth/login", { method: "POST", headers: { Cookie: cookie, "Content-Type": "application/json", [csrf.headerName]: csrf.token }, body: JSON.stringify({ email, password: "EcmsDemo-26!" }) });
  if (!login.ok) throw Error("Performance sign-in failed " + login.status);
  cookie = login.headers.get("set-cookie").split(";")[0];
  const refreshed = await (await fetch(base + "/auth/csrf", { headers: { Cookie: cookie } })).json();
  return { cookie, csrf: refreshed };
}
async function runOperation(session, path, method = "GET", label = path) {
  const start = performance.now();
  const response = await fetch(base + path, { method, headers: { Cookie: session.cookie, [session.csrf.headerName]: session.csrf.token } });
  const body = await response.json();
  const elapsed = performance.now() - start;
  if (performance.now() >= measuredFrom) (measurements[label] ||= []).push(elapsed);
  if (!response.ok) failures[label + ":" + response.status + ":" + body.code] = (failures[label + ":" + response.status + ":" + body.code] || 0) + 1;
  return body;
}
let measuredFrom;
(async () => {
  for (let i = 0; i < 20; i++) sessions.push(await authenticate(i < 4 ? "lan@example.test" : i < 6 ? "desk@example.test" : "perf" + (101 + i) + "@example.test"));
  const start = performance.now();
  measuredFrom = start + warmupMs;
  const end = measuredFrom + durationMs;
  console.log("Started 20 users, " + warmupMs / 1000 + "s warmup and " + durationMs / 1000 + "s measured interval.");
  await Promise.all(sessions.map(async (session, index) => {
    let step = 0;
    while (performance.now() < end) {
      if (index < 4) {
        const paths = ["/organizer/events/" + eventId, "/organizer/events/" + eventId + "/report", "/operations/events/" + eventId + "/registrations?pageSize=25"];
        await runOperation(session, paths[step % 3], "GET", ["workspace", "report", "participants"][step % 3]);
      } else if (index < 6) await runOperation(session, "/operations/events/" + eventId + "/registrations?pageSize=25", "GET", "staff participants");
      else if (step % 5 === 0) {
        const registration = await runOperation(session, "/events/" + eventId + "/registrations", "POST", "register");
        if (registration.id) await runOperation(session, "/me/registrations/" + registration.id + "/cancel", "POST", "cancel registration");
      } else await runOperation(session, step % 2 ? "/events?pageSize=25" : "/events/" + eventId + "/agenda", "GET", step % 2 ? "browse" : "agenda");
      step++;
      await pause(200);
    }
  }));
  const stats = {};
  for (const [label, values] of Object.entries(measurements)) {
    values.sort((a, b) => a - b);
    stats[label] = { samples: values.length, p50: Math.round(values[Math.floor(values.length * 0.5)] * 100) / 100, p95: Math.round(values[Math.floor(values.length * 0.95)] * 100) / 100 };
  }
  const result = { users: 20, warmupMs, durationMs, fixture: { events: 20, sessions: 200, initialRegistrations: 2000 }, machine: { cpu: os.cpus()[0].model, logicalCpus: os.cpus().length, memoryGiB: Math.round(os.totalmem() / 1073741824), platform: os.platform() }, stats, failures };
  fs.mkdirSync("target", { recursive: true });
  fs.writeFileSync("target/performance-results.json", JSON.stringify(result, null, 2));
  console.log(JSON.stringify(result));
  if (Object.keys(failures).length || Object.values(stats).some(s => s.p95 >= 1000)) process.exitCode = 1;
})().catch(error => { console.error(error.message); process.exitCode = 1; });
