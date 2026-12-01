import {
  test,
  expect,
  request,
  type APIRequestContext,
  type Page,
} from "@playwright/test";
import fs from "node:fs";
const prefix = "/api/v1";
const id = (n: number) =>
  "00000000-0000-4000-8000-" + String(n).padStart(12, "0");
type Capture = { path: string; method: string; status: number; body: unknown };
const captures: Capture[] = [];
const contexts: APIRequestContext[] = [];
async function api(email?: string) {
  const context = await request.newContext({
    baseURL: process.env.ECMS_WEB_ORIGIN ?? "http://127.0.0.1:5173",
  });
  contexts.push(context);
  if (email) {
    const c = await (await context.get(prefix + "/auth/csrf")).json();
    const response = await context.post(prefix + "/auth/login", {
      data: { email: email + "@example.test", password: "EcmsDemo-26!" },
      headers: { [c.headerName]: c.token },
    });
    expect(response.status()).toBe(200);
    captures.push({
      path: "/auth/login",
      method: "post",
      status: 200,
      body: await response.json(),
    });
  }
  return context;
}
async function call(
  context: APIRequestContext,
  method: string,
  path: string,
  data?: unknown,
  expected = 200,
) {
  let headers = {};
  if (method !== "get") {
    const response = await context.get(prefix + "/auth/csrf");
    const csrf = await response.json();
    captures.push({
      path: "/auth/csrf",
      method: "get",
      status: response.status(),
      body: csrf,
    });
    headers = { [csrf.headerName]: csrf.token };
  }
  const response = await context.fetch(prefix + path, {
    method,
    data,
    headers,
  });
  const body = response.status() === 204 ? null : await response.json();
  captures.push({
    path: path.split("?")[0]!,
    method,
    status: response.status(),
    body,
  });
  expect(
    response.status(),
    method + " " + path + " " + JSON.stringify(body),
  ).toBe(expected);
  return body;
}
test.afterAll(async () => {
  fs.mkdirSync("test-results", { recursive: true });
  fs.writeFileSync(
    "test-results/http-contract-capture.json",
    JSON.stringify(captures),
  );
  await Promise.all(contexts.map((c) => c.dispose()));
});
test("real HTTP contracts and complete cross-role lifecycle", async () => {
  const anonymous = await api(),
    admin = await api("admin"),
    organizer = await api("lan"),
    attendee = await api("mai"),
    staff = await api("desk"),
    other = await api("bao");
  await call(anonymous, "get", "/auth/me", undefined, 401);
  const noCsrf = await anonymous.post(prefix + "/auth/login", {
    data: { email: "lan@example.test", password: "bad" },
  });
  expect(noCsrf.status()).toBe(403);
  await call(
    anonymous,
    "post",
    "/auth/login",
    { email: "lan@example.test", password: "bad" },
    401,
  );
  await call(admin, "get", "/users?page=0&pageSize=2&sort=email");
  await call(admin, "get", "/users/" + id(1));
  const user = await call(
    admin,
    "post",
    "/users",
    {
      email: "created@example.test",
      displayName: "Created attendee",
      role: "ATTENDEE",
      active: true,
      password: "EcmsDemo-26!",
    },
    201,
  );
  await call(admin, "patch", "/users/" + user.id, {
    displayName: "Updated attendee",
  });
  await call(admin, "patch", "/users/" + id(1), { active: false }, 409);
  await call(organizer, "get", "/users", undefined, 403);
  const venue = await call(
    organizer,
    "post",
    "/venues",
    { name: "Integration Venue", address: "Local fixture", active: true },
    201,
  );
  await call(organizer, "get", "/venues/" + venue.id);
  await call(organizer, "patch", "/venues/" + venue.id, {
    address: "Updated fixture",
  });
  const room = await call(
    organizer,
    "post",
    "/rooms",
    { name: "Integration Room", venueId: venue.id, capacity: 20, active: true },
    201,
  );
  await call(organizer, "get", "/rooms/" + room.id);
  await call(organizer, "patch", "/rooms/" + room.id, { capacity: 22 });
  const speaker = await call(
    organizer,
    "post",
    "/speakers",
    {
      name: "Integration Speaker",
      bio: "Fixture",
      contactEmail: "",
      active: true,
    },
    201,
  );
  await call(organizer, "get", "/speakers/" + speaker.id);
  await call(organizer, "patch", "/speakers/" + speaker.id, {
    bio: "Updated fixture",
  });
  for (const kind of ["venues", "rooms", "speakers"])
    await call(organizer, "get", "/" + kind + "?pageSize=100");
  const event = await call(
    organizer,
    "post",
    "/organizer/events",
    {
      title: "Integrated lifecycle",
      description: "HTTP verification",
      type: "WORKSHOP",
      timezone: "Asia/Ho_Chi_Minh",
      startsAt: "2026-12-04T02:00:00.000Z",
      endsAt: "2026-12-04T08:00:00.000Z",
      capacity: 2,
      registrationOpensAt: "2026-11-27T02:00:00.000Z",
      registrationClosesAt: "2026-12-04T01:00:00.000Z",
      cancellationDeadline: "2026-12-04T01:30:00.000Z",
    },
    201,
  );
  const root = "/organizer/events/" + event.id;
  await call(organizer, "get", "/organizer/events");
  await call(organizer, "get", root);
  await call(organizer, "patch", root, {
    title: "Integrated lifecycle verified",
  });
  await call(organizer, "post", root + "/publish", undefined, 409);
  const session = await call(
    organizer,
    "post",
    root + "/sessions",
    {
      title: "Integrated booking",
      description: "Fixture",
      mode: "RESERVATION_REQUIRED",
      capacity: 1,
    },
    201,
  );
  await call(organizer, "patch", root + "/sessions/" + session.id, {
    description: "Updated session",
  });
  await call(organizer, "get", root + "/sessions");
  await call(organizer, "get", root + "/sessions/" + session.id);
  await call(organizer, "put", root + "/sessions/" + session.id + "/schedule", {
    roomId: room.id,
    startsAt: "2026-12-04T02:00:00.000Z",
    endsAt: "2026-12-04T03:00:00.000Z",
    reservationOpensAt: "2026-11-27T02:00:00.000Z",
    reservationClosesAt: "2026-12-04T02:00:00.000Z",
  });
  await call(organizer, "put", root + "/sessions/" + session.id + "/speakers", {
    speakerIds: [speaker.id],
  });
  await call(organizer, "put", root + "/staff", { staffIds: [id(4)] });
  await call(organizer, "get", root + "/staff");
  await call(organizer, "get", root + "/staff/eligible");
  await call(organizer, "post", root + "/publish");
  await call(anonymous, "get", "/events");
  await call(anonymous, "get", "/events/" + event.id);
  await call(anonymous, "get", "/events/" + event.id + "/agenda");
  await call(anonymous, "get", "/events/" + id(101), undefined, 404);
  const registration = await call(
    attendee,
    "post",
    "/events/" + event.id + "/registrations",
    undefined,
    201,
  );
  await call(
    attendee,
    "post",
    "/events/" + event.id + "/registrations",
    undefined,
    409,
  );
  const booking = await call(
    attendee,
    "post",
    "/events/" + event.id + "/sessions/" + session.id + "/reservations",
    undefined,
    201,
  );
  await call(
    attendee,
    "put",
    "/me/registrations/" + registration.id + "/bookmarks/" + session.id,
    undefined,
    204,
  );
  await call(attendee, "get", "/me/agenda");
  await call(attendee, "get", "/me/participation");
  await call(attendee, "get", "/me/registrations");
  await call(attendee, "get", "/me/registrations/" + registration.id);
  await call(attendee, "get", "/me/reservations");
  await call(
    other,
    "post",
    "/events/" + event.id + "/registrations",
    undefined,
    201,
  );
  await call(
    other,
    "post",
    "/events/" + event.id + "/sessions/" + session.id + "/reservations",
    undefined,
    409,
  );
  await call(staff, "get", "/operations/events");
  await call(staff, "get", "/operations/events/" + event.id);
  await call(staff, "get", "/operations/events/" + event.id + "/participants");
  await call(
    staff,
    "get",
    "/operations/events/" + event.id + "/registrations?attended=false",
  );
  await call(
    staff,
    "get",
    "/operations/events/" +
      event.id +
      "/sessions/" +
      session.id +
      "/reservations",
  );
  await call(attendee, "post", "/me/reservations/" + booking.id + "/cancel");
  await call(
    attendee,
    "delete",
    "/me/registrations/" + registration.id + "/bookmarks/" + session.id,
    undefined,
    204,
  );
  await call(
    attendee,
    "post",
    "/me/registrations/" + registration.id + "/cancel",
  );
  const notices = await call(attendee, "get", "/me/notifications");
  await call(attendee, "patch", "/me/notifications/" + notices.items[0].id, {
    read: true,
  });
  await call(organizer, "get", root + "/report");
  await call(organizer, "post", root + "/sessions/" + session.id + "/cancel");
  await call(organizer, "post", root + "/cancel");
  await call(organizer, "post", "/organizer/events/" + id(106) + "/start");
  await call(organizer, "post", "/organizer/events/" + id(107) + "/complete");
  await call(
    staff,
    "post",
    "/operations/events/" + id(102) + "/sessions/" + id(205) + "/check-ins",
    { code: "EC-301-K7M" },
    409,
  );
  const first = await call(
    staff,
    "post",
    "/operations/events/" + id(102) + "/check-ins",
    { code: "EC-301-K7M" },
  );
  const duplicate = await call(
    staff,
    "post",
    "/operations/events/" + id(102) + "/check-ins",
    { code: "EC-301-K7M" },
  );
  expect(duplicate.outcome).toBe("EXISTING");
  expect(duplicate.checkedInAt).toBe(first.checkedInAt);
  await call(
    staff,
    "post",
    "/operations/events/" + id(102) + "/sessions/" + id(205) + "/check-ins",
    { code: "EC-301-K7M" },
  );
  const report = await call(
    organizer,
    "get",
    "/organizer/events/" + id(102) + "/report",
  );
  expect(report.confirmed).toBe(3);
  expect(report.checkedIn).toBe(2);
  const oldCsrf = await (await other.get(prefix + "/auth/csrf")).json();
  await call(other, "post", "/auth/logout", undefined, 204);
  expect(
    (
      await other.post(prefix + "/auth/login", {
        data: { email: "bao@example.test", password: "EcmsDemo-26!" },
        headers: { [oldCsrf.headerName]: oldCsrf.token },
      })
    ).status(),
  ).toBe(403);
});
async function signIn(page: Page, name: string) {
  await page.goto("/login");
  await page.getByLabel("Email address").fill(name + "@example.test");
  await page.getByLabel("Password", { exact: true }).fill("EcmsDemo-26!");
  await page.getByRole("button", { name: "Sign in", exact: true }).click();
  await expect(page).not.toHaveURL(/login/);
}
test("browser organizer creates and edits a real event; attendee reads historical agenda", async ({
  page,
  browser,
}) => {
  const errors: string[] = [];
  page.on("pageerror", (e) => errors.push(e.message));
  await signIn(page, "lan");
  await expect(
    page.getByRole("heading", { name: "Your events" }),
  ).toBeVisible();
  await page.goto("/organizer/events/new");
  await page
    .getByLabel("Event title", { exact: true })
    .fill("Browser integration event");
  await page.getByRole("button", { name: "Create draft", exact: true }).click();
  await expect(
    page.getByRole("heading", {
      name: "Browser integration event",
      exact: true,
    }),
  ).toBeVisible();
  await page.getByRole("link", { name: "Edit event", exact: true }).click();
  await page
    .getByLabel("Event title", { exact: true })
    .fill("Browser integration edited");
  await page.getByRole("button", { name: "Save event", exact: true }).click();
  await expect(
    page.getByRole("heading", {
      name: "Browser integration edited",
      exact: true,
    }),
  ).toBeVisible();
  const context = await browser.newContext({
    viewport: { width: 390, height: 844 },
  });
  const attendee = await context.newPage();
  await signIn(attendee, "mai");
  await attendee.goto("/me/registrations");
  await expect(
    attendee.getByRole("heading", { name: "My registrations" }),
  ).toBeVisible();
  await attendee.goto("/me/agenda");
  await expect(
    attendee.getByRole("heading", { name: "Personal agenda" }),
  ).toBeVisible();
  expect(
    await attendee.evaluate(
      () => document.documentElement.scrollWidth <= window.innerWidth,
    ),
  ).toBeTruthy();
  await attendee.goto("/me/notifications");
  await expect(
    attendee.getByRole("heading", { name: "Notifications", exact: true }),
  ).toBeVisible();
  expect(errors).toEqual([]);
  await context.close();
});

test("HTTP validation, stale session revocation, staff scope and public privacy", async () => {
  const admin = await api("admin"),
    organizer = await api("lan"),
    staff = await api("desk");
  const fresh = await call(
    admin,
    "post",
    "/users",
    {
      email: "revocation@example.test",
      displayName: "Revocation fixture",
      role: "ATTENDEE",
      active: true,
      password: "EcmsDemo-26!",
    },
    201,
  );
  const old = await api("revocation");
  await call(admin, "patch", "/users/" + fresh.id, { active: false });
  await call(admin, "patch", "/users/" + fresh.id, { active: true });
  await call(old, "get", "/auth/me", undefined, 401);
  const renewed = await api("revocation");
  await call(renewed, "get", "/auth/me");
  await call(admin, "patch", "/users/" + fresh.id, { role: "STAFF" });
  await call(renewed, "get", "/me/participation", undefined, 403);
  await call(renewed, "get", "/operations/events");
  await call(admin, "patch", "/users/" + fresh.id, { role: "ATTENDEE" });
  expect((await call(renewed, "get", "/auth/me")).role).toBe("ATTENDEE");
  await call(
    organizer,
    "get",
    "/organizer/events?status=CONFIRMED",
    undefined,
    400,
  );
  await call(organizer, "get", "/organizer/events?page=-1", undefined, 400);
  await call(organizer, "post", "/venues", { name: "Missing active" }, 400);
  await call(
    organizer,
    "patch",
    "/organizer/events/" + id(101),
    { startsAt: "2026-12-03T02:00:00.123456Z" },
    422,
  );
  await call(organizer, "put", "/organizer/events/" + id(102) + "/staff", {
    staffIds: [],
  });
  await call(staff, "get", "/operations/events/" + id(102), undefined, 404);
  await call(
    staff,
    "post",
    "/operations/events/" + id(102) + "/check-ins",
    { code: "EC-301-K7M" },
    404,
  );
  await call(organizer, "put", "/organizer/events/" + id(102) + "/staff", {
    staffIds: [id(4)],
  });
  const anon = await api();
  const publicData = await call(anon, "get", "/events/" + id(102) + "/agenda");
  for (const speaker of publicData.speakers)
    expect(speaker).not.toHaveProperty("contactEmail");
  expect(JSON.stringify(publicData)).not.toContain("attendeeId");
  const report = await call(
    organizer,
    "get",
    "/organizer/events/" + id(104) + "/report",
  );
  expect(report.rate).toBeNull();
});
test("browser staff desk and administrator account edit use real HTTP", async ({
  page,
  browser,
}) => {
  await signIn(page, "desk");
  await page.goto("/staff/events/" + id(102) + "/check-in");
  await expect(
    page.getByRole("heading", { name: "Event check-in", exact: true }),
  ).toBeVisible();
  await page
    .getByLabel("Registration code", { exact: true })
    .fill("EC-301-K7M");
  await page
    .getByRole("button", { name: "Check in attendee", exact: true })
    .click();
  await expect(
    page.getByRole("status").filter({ hasText: /Already checked in/ }),
  ).toBeVisible();
  await page.goto("/staff/events/" + id(102) + "/attendees");
  await page.getByLabel("Participant session").selectOption(id(205));
  await page.getByPlaceholder("Search name, email or code").fill("Mai");
  await expect(
    page.getByRole("row").filter({ hasText: "mai@example.test" }),
  ).toContainText("EC-301-K7M");
  const context = await browser.newContext();
  const admin = await context.newPage();
  await signIn(admin, "admin");
  await admin
    .getByRole("row")
    .filter({ hasText: "Revocation fixture" })
    .getByRole("link", { name: "Edit", exact: true })
    .click();
  await admin
    .getByLabel("Full name", { exact: true })
    .fill("Browser account edited");
  await admin
    .getByRole("button", { name: "Save account", exact: true })
    .click();
  await expect(
    admin.getByRole("row").filter({ hasText: "Browser account edited" }),
  ).toBeVisible();
  await context.close();
});
