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
type Capture = {
  path: string;
  method: string;
  status: number;
  body: unknown;
  contentType?: string;
  byteLength?: number;
};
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
  multipart = false,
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
    ...(multipart
      ? {
          multipart: data as NonNullable<
            Parameters<APIRequestContext["fetch"]>[1]
          >["multipart"],
        }
      : { data }),
    headers,
  });
  const contentType = response.headers()["content-type"]?.split(";")[0];
  const image = contentType?.startsWith("image/")
    ? await response.body()
    : undefined;
  const body =
    response.status() === 204 || image ? null : await response.json();
  captures.push({
    path: path.split("?")[0]!,
    method,
    status: response.status(),
    body,
    ...(image ? { contentType, byteLength: image.length } : {}),
  });
  expect(
    response.status(),
    method + " " + path + " " + JSON.stringify(body),
  ).toBe(expected);
  return image ?? body;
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
  await call(attendee, "get", "/me/registrations/groups/current");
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
    "post",
    "/me/registrations/" + registration.id + "/cancel",
  );
  await call(attendee, "get", "/me/registrations/groups/history");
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
test("event overlap warns before registration and on the personal calendar", async ({
  page,
}) => {
  const organizer = await api("lan");
  async function publish(title: string, room: number) {
    const event = await call(
      organizer,
      "post",
      "/organizer/events",
      {
        title,
        description: "",
        type: "WORKSHOP",
        timezone: "Asia/Ho_Chi_Minh",
        startsAt: "2027-02-24T02:00:00Z",
        endsAt: "2027-02-24T05:00:00Z",
        capacity: 5,
        registrationOpensAt: "2026-11-27T02:00:00Z",
        registrationClosesAt: "2027-02-24T01:00:00Z",
        cancellationDeadline: "2027-02-24T01:30:00Z",
      },
      201,
    );
    const root = "/organizer/events/" + event.id;
    const session = await call(
      organizer,
      "post",
      root + "/sessions",
      {
        title: title + " session",
        description: "",
        mode: "RESERVATION_REQUIRED",
        capacity: 2,
      },
      201,
    );
    await call(organizer, "put", root + "/sessions/" + session.id + "/schedule", {
      roomId: id(room),
      startsAt: "2027-02-24T02:30:00Z",
      endsAt: "2027-02-24T03:30:00Z",
      reservationOpensAt: "2026-11-27T02:00:00Z",
      reservationClosesAt: "2027-02-24T02:30:00Z",
    });
    await call(organizer, "post", root + "/publish");
    return { eventId: event.id, sessionId: session.id };
  }
  const first = await publish("Coastal workshop", 21);
  const second = await publish("Mapping workshop", 22);
  const attendee = await api("mai");
  const registration = await call(
    attendee,
    "post",
    "/events/" + first.eventId + "/registrations",
    undefined,
    201,
  );
  expect(registration.conflicts).toEqual([]);
  await call(
    attendee,
    "post",
    "/events/" + first.eventId + "/sessions/" + first.sessionId + "/reservations",
    undefined,
    201,
  );
  await signIn(page, "mai");
  await page.goto("/events/" + second.eventId);
  const warning = page.getByRole("status").filter({
    hasText: "Overlapping event registrations",
  });
  await expect(warning).toContainText("Coastal workshop");
  await expect(warning).toContainText("24 Feb 2027 09:00 to 24 Feb 2027 12:00");
  const committed = page.waitForResponse(
    (response) =>
      response.request().method() === "POST" &&
      response.url().endsWith("/events/" + second.eventId + "/registrations"),
  );
  await page.getByRole("button", { name: "Register for event" }).click();
  const response = await committed;
  expect(response.status()).toBe(201);
  expect((await response.json()).conflicts).toEqual([
    expect.objectContaining({ id: first.eventId, title: "Coastal workshop" }),
  ]);
  const confirmation = page.getByRole("dialog", {
    name: "Registration confirmed",
  });
  await expect(
    confirmation.getByText("Overlapping event registrations"),
  ).toBeVisible();
  await confirmation
    .getByRole("button", { name: "Continue to programme" })
    .click();
  await page
    .getByRole("button", { name: "Reserve session", exact: true })
    .click();
  await expect(page.getByRole("alert")).toContainText(
    "overlaps another reserved session",
  );
  await page.goto("/profile");
  await expect(warning).toContainText("Coastal workshop");
  await expect(warning).toContainText("Mapping workshop");
});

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
  await attendee.goto("/me/subscriptions");
  await expect(
    attendee.getByRole("heading", { name: "Subscribed events" }),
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
  const staff = await api("desk");
  await call(staff, "post", "/operations/events/" + id(102) + "/check-ins", {
    code: "EC-301-K7M",
  });
  const owner = await api("admin");
  await call(
    owner,
    "post",
    "/users",
    {
      email: "browser-editor@example.test",
      displayName: "Browser editor fixture",
      role: "ATTENDEE",
      active: true,
      password: "EcmsDemo-26!",
    },
    201,
  );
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
    .getByPlaceholder("Search name or email")
    .fill("browser-editor@example.test");
  await admin
    .getByRole("row")
    .filter({ hasText: "Browser editor fixture" })
    .getByRole("link", { name: "Edit", exact: true })
    .click();
  await admin
    .getByLabel("Full name", { exact: true })
    .fill("Browser account edited");
  await admin
    .getByRole("button", { name: "Save account", exact: true })
    .click();
  await admin
    .getByPlaceholder("Search name or email")
    .fill("browser-editor@example.test");
  await expect(
    admin.getByRole("row").filter({ hasText: "Browser account edited" }),
  ).toBeVisible();
  await context.close();
});

test("event covers, discovery filters, QR passes and waitlists across roles", async ({
  page,
  browser,
}) => {
  const organizer = await api("lan"),
    attendee = await api("mai"),
    second = await api("bao"),
    third = await api("anh"),
    anonymous = await api();
  const created = await call(
    organizer,
    "post",
    "/organizer/events",
    {
      title: "Product upgrade rehearsal",
      description: "Searchable graphite workshop",
      type: "WORKSHOP",
      timezone: "Asia/Ho_Chi_Minh",
      capacity: 2,
      startsAt: "2026-12-13T02:00:00.000Z",
      endsAt: "2026-12-13T08:00:00.000Z",
      registrationOpensAt: "2026-11-27T02:00:00.000Z",
      registrationClosesAt: "2026-12-13T01:00:00.000Z",
      cancellationDeadline: "2026-12-13T01:30:00.000Z",
    },
    201,
  );
  const root = "/organizer/events/" + created.id;
  const publicPath = "/events/" + created.id;
  const png = Buffer.from(
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jR90AAAAASUVORK5CYII=",
    "base64",
  );
  const bad = {
    name: "invalid.png",
    mimeType: "image/png",
    buffer: Buffer.from("not an image"),
  };
  await call(organizer, "put", root + "/cover", { image: bad }, 422, true);
  await call(
    organizer,
    "put",
    root + "/cover",
    { image: { name: "cover.png", mimeType: "image/png", buffer: png } },
    204,
    true,
  );
  const draft = await call(organizer, "get", root);
  expect(draft.event.coverKey).toBeTruthy();
  await call(anonymous, "get", publicPath + "/cover", undefined, 404);

  const session = await call(
    organizer,
    "post",
    root + "/sessions",
    {
      title: "Graphite lab",
      description: "",
      mode: "RESERVATION_REQUIRED",
      capacity: 1,
    },
    201,
  );
  await call(organizer, "put", root + "/sessions/" + session.id + "/schedule", {
    roomId: id(21),
    startsAt: "2026-12-13T02:00:00.000Z",
    endsAt: "2026-12-13T03:00:00.000Z",
    reservationOpensAt: "2026-11-27T02:00:00.000Z",
    reservationClosesAt: "2026-12-13T02:00:00.000Z",
  });
  await call(organizer, "post", root + "/publish");
  const cover = await call(
    anonymous,
    "get",
    publicPath + "/cover?v=" + draft.event.coverKey,
  );
  expect(cover.subarray(0, 8).equals(png.subarray(0, 8))).toBe(true);
  await call(organizer, "delete", root + "/cover", undefined, 204);
  await call(anonymous, "get", publicPath + "/cover", undefined, 404);

  await signIn(page, "lan");
  await page.goto(root + "/edit");
  await page
    .getByLabel("Choose cover image")
    .setInputFiles({ name: "cover.png", mimeType: "image/png", buffer: png });
  await expect(page.locator(".cover-editor img")).toBeVisible();
  await page.getByRole("button", { name: "Save cover" }).click();
  await expect(page.locator(".cover-editor img")).toHaveAttribute(
    "src",
    /\/api\/v1\/events\/.+\/cover\?v=/,
  );

  const firstRevision = await page
    .locator(".cover-editor img")
    .getAttribute("src");
  await page.getByLabel("Choose cover image").setInputFiles({
    name: "replacement.png",
    mimeType: "image/png",
    buffer: png,
  });
  await page.getByRole("button", { name: "Save cover" }).click();
  await expect(page.locator(".cover-editor img")).toHaveAttribute(
    "src",
    /\/cover\?v=/,
  );
  await expect(page.locator(".cover-editor img")).not.toHaveAttribute(
    "src",
    firstRevision!,
  );
  await page.goto("/organizer/events");
  await page
    .getByPlaceholder("Search events")
    .fill("Product upgrade rehearsal");
  const card = page.getByRole("link").filter({
    has: page.getByRole("heading", {
      name: "Product upgrade rehearsal",
      exact: true,
    }),
  });
  await expect(card.locator("img")).toBeVisible();
  const discovery = await call(
    anonymous,
    "get",
    "/events?q=graphite&type=WORKSHOP&phase=upcoming&registration=open&venue=Riverside&from=2026-12-13&to=2026-12-13&space=available&sort=-publishedAt&pageSize=1",
  );
  expect(discovery.total).toBe(1);
  expect(discovery.items[0].event.id).toBe(created.id);
  await call(
    anonymous,
    "get",
    "/events?from=2026-12-14&to=2026-12-13",
    undefined,
    400,
  );

  const context = await browser.newContext({
    baseURL: process.env.ECMS_WEB_ORIGIN ?? "http://127.0.0.1:5173",
    viewport: { width: 390, height: 844 },
  });
  const guest = await context.newPage();
  await signIn(guest, "mai");
  await guest.goto(publicPath);
  await expect(guest.locator(".detail-cover img")).toBeVisible();
  await guest.getByRole("button", { name: "Register for event" }).click();
  const confirmation = guest.getByRole("dialog", {
    name: "Registration confirmed",
  });
  await expect(confirmation.getByTestId("registration-qr")).toBeVisible();
  await expect(confirmation.locator("code")).toHaveText(
    /^[A-HJ-KM-NP-Z2-9]{5}-[A-HJ-KM-NP-Z2-9]{5}$/,
  );
  await confirmation.getByRole("link", { name: "View my pass" }).click();
  await expect(guest.getByTestId("registration-qr")).toBeVisible();
  await expect(guest.locator(".pass-cover img")).toBeVisible();
  expect(
    await guest.evaluate(
      () => document.documentElement.scrollWidth <= innerWidth,
    ),
  ).toBe(true);
  await guest.screenshot({
    path: "test-results/registration-pass-mobile.png",
    fullPage: true,
  });
  await context.close();

  const secondRegistration = await call(
    second,
    "post",
    publicPath + "/registrations",
    undefined,
    201,
  );
  const eventQueue = "/me/waitlist/events/" + created.id;
  const sessionQueue = eventQueue + "/sessions/" + session.id;
  await call(third, "put", eventQueue, undefined, 204);
  await call(third, "put", eventQueue, undefined, 204);
  const booking = await call(
    attendee,
    "post",
    publicPath + "/sessions/" + session.id + "/reservations",
    undefined,
    201,
  );
  await call(second, "put", sessionQueue, undefined, 204);
  const counts = await call(organizer, "get", root + "/waitlist");
  expect(counts.entries).toEqual([
    { sessionId: null, count: 1 },
    { sessionId: session.id, count: 1 },
  ]);
  await call(second, "delete", sessionQueue, undefined, 204);
  await call(second, "put", sessionQueue, undefined, 204);
  await call(attendee, "post", "/me/reservations/" + booking.id + "/cancel");
  expect(
    (await call(second, "get", "/me/participation")).waitlist,
  ).toHaveLength(1);
  await call(
    second,
    "post",
    publicPath + "/sessions/" + session.id + "/reservations",
    undefined,
    201,
  );
  expect(
    (await call(second, "get", "/me/participation")).waitlist,
  ).toHaveLength(0);
  await call(third, "delete", eventQueue, undefined, 204);
  await call(third, "put", eventQueue, undefined, 204);
  await call(
    second,
    "post",
    "/me/registrations/" + secondRegistration.id + "/cancel",
  );
  await call(third, "post", publicPath + "/registrations", undefined, 201);
  expect((await call(organizer, "get", root + "/waitlist")).entries).toEqual(
    [],
  );
  await page.goto(root + "/edit");
  await page.getByRole("button", { name: "Remove cover", exact: true }).click();
  await page
    .getByRole("dialog")
    .getByRole("button", { name: "Remove cover", exact: true })
    .click();
  await expect(page.locator(".cover-editor img")).toHaveCount(0);
  await call(anonymous, "get", publicPath + "/cover", undefined, 404);
});

test("filters, calendar navigation and cover upload while creating a draft", async ({
  page,
}) => {
  const anonymous = await api(),
    organizer = await api("lan");
  for (const option of [
    "q=Practice",
    "type=CONFERENCE",
    "status=ONGOING",
    "phase=ongoing",
    "registration=closed",
    "venue=Riverside",
    "from=2026-12-01",
    "to=2026-12-02",
    "space=available",
    ...["startsAt", "-startsAt", "title", "-publishedAt", "-seatsLeft"].map(
      (sort) => "sort=" + sort,
    ),
  ]) {
    const result = await call(
      anonymous,
      "get",
      "/events?page=0&pageSize=2&" + option,
    );
    expect(result.pageSize).toBe(2);
    expect(result.items.length).toBeLessThanOrEqual(2);
  }
  const filter =
    "/events?q=Practice&type=CONFERENCE&venue=Riverside&phase=ongoing&registration=closed&from=2026-12-01&to=2026-12-01&sort=-seatsLeft&pageSize=1";
  const first = await call(anonymous, "get", filter + "&page=0");
  const second = await call(anonymous, "get", filter + "&page=1");
  expect(first.items[0].event.title).toBe("Design Practice Day");
  expect(second.total).toBe(first.total);
  expect(second.items).toHaveLength(0);
  await call(anonymous, "get", "/events?space=unknown", undefined, 400);
  const calendarPath =
    "/organizer/calendar?from=2026-12-01T00%3A00%3A00Z&to=2026-12-07T00%3A00%3A00Z";
  const own = await call(organizer, "get", calendarPath);
  expect(
    own.entries.some((entry: { eventId: string }) => entry.eventId === id(102)),
  ).toBe(true);
  expect(
    own.entries.some((entry: { eventId: string }) => entry.eventId === id(103)),
  ).toBe(false);
  await call(anonymous, "get", calendarPath, undefined, 401);
  await call(
    organizer,
    "get",
    "/organizer/calendar?from=2026-12-01T00%3A00%3A00Z&to=2027-06-01T00%3A00%3A00Z",
    undefined,
    400,
  );

  await page.goto("/events");
  await page.getByRole("button", { name: "Filters", exact: true }).click();
  await page
    .getByLabel("Registration window", { exact: true })
    .selectOption("");
  await page.getByLabel("Sort events").selectOption("-seatsLeft");
  await page
    .getByRole("textbox", { name: "Search events" })
    .fill("Design Practice");
  await expect(
    page.getByRole("heading", { name: "Design Practice Day", exact: true }),
  ).toBeVisible();
  await expect(page.getByRole("alert")).toHaveCount(0);

  await signIn(page, "lan");
  await page.getByRole("link", { name: "Calendar", exact: true }).click();
  await expect(
    page.getByRole("heading", { name: "Planning calendar", exact: true }),
  ).toBeVisible();
  await page.getByLabel("Calendar date", { exact: true }).fill("2026-12-01");
  await page.getByLabel("Calendar view", { exact: true }).selectOption("day");
  await expect(
    page.getByRole("button", {
      name: "Design Practice Day, event",
      exact: true,
    }),
  ).toBeVisible();
  await page
    .getByRole("button", { name: "Design Practice Day, event", exact: true })
    .click();
  await page
    .getByRole("dialog")
    .getByRole("link", { name: "Open event", exact: true })
    .click();
  await page
    .getByRole("link", { name: "Sessions & schedule", exact: true })
    .click();
  await expect(
    page.getByRole("region", { name: "Room timetable" }),
  ).toBeVisible();
  await page
    .getByLabel("Schedule room", { exact: true })
    .selectOption({ label: "Lab B" });
  await expect(
    page.getByRole("button", { name: /Design Review/ }),
  ).toBeVisible();
  await page.getByRole("link", { name: "Calendar", exact: true }).click();
  await page.getByLabel("Calendar view", { exact: true }).selectOption("week");
  await page.getByRole("button", { name: "Next period", exact: true }).click();
  await expect(page.getByLabel("Calendar date", { exact: true })).toHaveValue(
    "2026-12-08",
  );
  await page.getByLabel("Calendar view", { exact: true }).selectOption("month");
  await page.getByRole("button", { name: "Today", exact: true }).click();
  await page.getByRole("button", { name: "18 Dec 2026", exact: true }).click();
  await page
    .getByRole("button", {
      name: "Create event 18 Dec 2026 10:00",
      exact: true,
    })
    .click();
  await expect(page.getByLabel("Event start", { exact: true })).toHaveValue(
    "2026-12-18T10:00",
  );

  const png = Buffer.from(
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jR90AAAAASUVORK5CYII=",
    "base64",
  );
  await page.getByLabel("Event title").fill("Calendar draft with cover");
  await page
    .getByLabel("Choose cover image")
    .setInputFiles({ name: "cover.png", mimeType: "image/png", buffer: png });
  await expect(page.locator(".draft-cover img")).toBeVisible();
  await page.getByRole("button", { name: "Create draft", exact: true }).click();
  await expect(
    page.getByRole("heading", {
      name: "Calendar draft with cover",
      exact: true,
    }),
  ).toBeVisible();
  await page.getByRole("link", { name: "Edit event", exact: true }).click();
  await page.reload();
  await expect(page.locator(".cover-editor img")).toHaveAttribute(
    "src",
    /\/cover\?v=/,
  );
});

test("profile editing, session revocation and personal booking links", async ({
  page,
}) => {
  const admin = await api("admin"),
    anonymous = await api();
  await call(
    anonymous,
    "patch",
    "/auth/profile",
    { displayName: "Nobody", email: "nobody@example.test" },
    401,
  );
  const created = await call(
    admin,
    "post",
    "/users",
    {
      email: "profile-fixture@example.test",
      displayName: "Profile Fixture",
      role: "ATTENDEE",
      active: true,
      password: "EcmsDemo-26!",
    },
    201,
  );
  const old = await api("profile-fixture"),
    other = await api("profile-fixture");
  await call(
    old,
    "patch",
    "/auth/profile",
    {
      displayName: "Updated",
      email: "mai@example.test",
      currentPassword: "EcmsDemo-26!",
    },
    409,
  );
  await call(
    old,
    "patch",
    "/auth/profile",
    {
      displayName: "Updated",
      email: "profile-new@example.test",
      currentPassword: "wrong",
    },
    409,
  );
  await call(
    old,
    "patch",
    "/auth/profile",
    {
      displayName: "Updated",
      email: "profile-fixture@example.test",
      role: "ADMIN",
    },
    400,
  );
  await call(
    old,
    "patch",
    "/auth/profile",
    {
      displayName: "Updated",
      email: "profile-fixture@example.test",
      active: false,
    },
    400,
  );
  const same = await call(old, "patch", "/auth/profile", {
    displayName: "Updated",
    email: "profile-fixture@example.test",
  });
  expect(same.signInRequired).toBe(false);
  expect((await call(old, "get", "/auth/me")).displayName).toBe("Updated");
  await signIn(page, "profile-fixture");
  await page.getByRole("link", { name: "My Profile", exact: true }).click();
  await page
    .getByLabel("Display name", { exact: true })
    .fill("Profile saved in browser");
  await page
    .getByLabel("Email address", { exact: true })
    .fill("profile-new@example.test");
  await page
    .getByLabel("Current password", { exact: true })
    .fill("EcmsDemo-26!");
  await page.getByRole("button", { name: "Save profile", exact: true }).click();
  await expect(page).toHaveURL(/login/);
  await call(other, "get", "/auth/me", undefined, 401);
  await signIn(page, "profile-new");
  expect((await call(admin, "get", "/users/" + created.id)).role).toBe(
    "ATTENDEE",
  );
  await page.getByRole("button", { name: "Sign out", exact: true }).click();

  await signIn(page, "mai");
  await page.getByRole("link", { name: "My Profile", exact: true }).click();
  await expect(
    page.getByRole("heading", {
      name: "My bookings and reservations",
      exact: true,
    }),
  ).toBeVisible();
  await page.getByLabel("Calendar view", { exact: true }).selectOption("day");
  await expect(
    page.getByRole("button", {
      name: "Design Practice Day, event",
      exact: true,
    }),
  ).toBeVisible();
  const booking = page
    .locator(".profile-record")
    .filter({
      has: page.getByRole("heading", { name: "Design Review", exact: true }),
    })
    .first();
  const nextBookingPage = page.getByRole("button", {
    name: "Next page",
    exact: true,
  });
  for (
    let pageIndex = 0;
    pageIndex < 8 && !(await booking.count());
    pageIndex++
  ) {
    if (!(await nextBookingPage.isEnabled())) break;
    await nextBookingPage.click();
  }
  await expect(booking).toBeVisible();
  await booking
    .getByRole("link", { name: "View session", exact: true })
    .click();
  await expect(page).toHaveURL(/#session-/);
  await expect(page.locator("article[data-linked-record]")).toBeFocused();
  await expect(page.locator("article[data-linked-record]")).toContainText(
    "Design Review",
  );
  await page.getByRole("link", { name: "My Profile", exact: true }).click();
  await page
    .getByLabel("Participation period", { exact: true })
    .selectOption("cancelled");
  await expect(page.locator(".profile-record").first()).toBeVisible();
});

test("discovery, subscriptions, grouped reservations and live inbox recovery", async ({
  page,
}) => {
  const organizer = await api("lan");
  const attendee = await api("bao");
  await signIn(page, "bao");
  await page.goto("/events");
  await expect(
    page.getByRole("combobox", { name: "Registration window" }),
  ).toHaveValue("open");
  await page.getByPlaceholder("Search events").fill("Urban Mobility Lab");
  await page
    .getByRole("link")
    .filter({ has: page.getByRole("heading", { name: "Urban Mobility Lab" }) })
    .click();
  await page.getByRole("link", { name: "Back to events" }).click();
  await expect(page.getByPlaceholder("Search events")).toHaveValue(
    "Urban Mobility Lab",
  );
  await page
    .getByRole("link")
    .filter({ has: page.getByRole("heading", { name: "Urban Mobility Lab" }) })
    .click();
  const crossing = page.locator("article").filter({
    has: page.getByRole("heading", { name: "Design a Safer Crossing" }),
  });
  await crossing
    .getByRole("button", { name: "Reserve session", exact: true })
    .click();
  await expect(
    crossing.getByRole("button", { name: "Cancel reservation", exact: true }),
  ).toBeVisible();
  await page
    .getByRole("link", { name: "My registrations", exact: true })
    .click();
  await expect(
    page.getByRole("link", { name: "Design a Safer Crossing", exact: true }),
  ).toBeVisible();
  await page.getByRole("link", { name: "History", exact: true }).click();
  await expect(
    page.getByRole("link", { name: "Design a Safer Crossing", exact: true }),
  ).toHaveCount(0);
  await call(attendee, "get", "/me/subscriptions?registration=open");
  await call(
    attendee,
    "delete",
    "/me/subscriptions/" + id(803),
    undefined,
    204,
  );
  await call(attendee, "put", "/me/subscriptions/" + id(803), undefined, 204);
  await call(attendee, "put", "/me/subscriptions/" + id(806), undefined, 204);
  await page.goto("/me/subscriptions");
  await expect(
    page.getByRole("heading", { name: "Public Library Exchange" }),
  ).toBeVisible();
  const stream = await page.evaluate(async () => {
    const response = await fetch("/api/v1/me/notifications/stream");
    const reader = response.body!.getReader();
    let first = "";
    try {
      while (!first.includes("\n\n")) {
        const chunk = await reader.read();
        if (chunk.done) break;
        first += new TextDecoder().decode(chunk.value, { stream: true });
      }
    } finally {
      void reader.cancel();
    }
    return {
      status: response.status,
      body: first,
      contentType: response.headers.get("content-type")?.split(";")[0],
    };
  });
  expect(stream.status).toBe(200);
  expect(stream.body).toContain("event:snapshot");
  captures.push({ path: "/me/notifications/stream", method: "get", ...stream });
  await page.getByRole("button", { name: /^Notifications/ }).click();
  await expect(page.locator("#bell-inbox")).toBeVisible();
  await page.keyboard.press("Escape");
  await call(organizer, "post", "/organizer/events/" + id(803) + "/cancel");
  await expect(
    page.locator(".notification-toast").getByText("Public Library Exchange"),
  ).toBeVisible();
  await expect(
    page.getByRole("button", { name: /Notifications, [1-9]/ }),
  ).toBeVisible();
  await page.getByRole("button", { name: /^Notifications/ }).click();
  await expect(
    page.locator("#bell-inbox").getByText("Public Library Exchange"),
  ).toBeVisible();
  await expect(
    page.locator("#bell-inbox").getByText("No more notifications"),
  ).toBeVisible();
  await expect
    .poll(
      async () =>
        (await call(attendee, "get", "/me/notifications/unread-count"))
          .unreadCount,
    )
    .toBe(0);
  await page.goto("about:blank");
  await call(organizer, "post", "/organizer/events/" + id(806) + "/cancel");
  await page.goto("/me/subscriptions");
  await expect(
    page.getByRole("button", { name: /Notifications, [1-9]/ }),
  ).toBeVisible();
  await expect(
    page
      .locator(".notification-toast")
      .getByText("Coastal Monitoring Symposium"),
  ).toHaveCount(0);
  const first = await call(attendee, "get", "/me/notifications?limit=1");
  expect(first.hasMore).toBe(true);
  const next = await call(
    attendee,
    "get",
    "/me/notifications?limit=1&cursor=" + first.nextCursor,
  );
  expect(next.items[0].id).not.toBe(first.items[0].id);
  const allNotices = await call(attendee, "get", "/me/notifications?limit=50");
  const alreadyRead = allNotices.items.find(
    (item: { title: string }) => item.title === "Public Library Exchange",
  );
  expect(alreadyRead.readAt).not.toBeNull();
  await call(
    attendee,
    "patch",
    "/me/notifications/read",
    { ids: [alreadyRead.id] },
    204,
  );
  await page.route(/\/api\/v1\/me\/notifications(?:\?|$)/, async (route) => {
    const url = new URL(route.request().url());
    url.searchParams.set("limit", "1");
    await route.continue({ url: url.toString() });
  });
  const paginated = page.waitForResponse(
    (response) =>
      response.url().includes("/me/notifications?") &&
      response.url().includes("cursor="),
  );
  await page.goto("/me/notifications");
  expect((await paginated).ok()).toBe(true);
  await page.getByRole("button", { name: "Mark all as read" }).click();
  await expect(
    page.getByRole("button", { name: "Mark all as read" }),
  ).toBeDisabled();
  await page
    .getByRole("link")
    .filter({ hasText: "Coastal Monitoring Symposium" })
    .click();
  await expect(
    page.getByRole("heading", {
      name: "Coastal Monitoring Symposium",
      exact: true,
    }),
  ).toBeVisible();
  await call(attendee, "patch", "/me/notifications/read-all", undefined, 204);
});
