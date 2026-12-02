import { test, expect, type Page } from "@playwright/test";
import AxeBuilder from "@axe-core/playwright";
const live = process.env.ECMS_E2E_MODE === "http";
const accounts: Record<string, string> = {
  Organizer: "lan",
  Attendee: "mai",
  "Event staff": "desk",
  Administrator: "admin",
};
async function login(
  page: Page,
  role: "Organizer" | "Attendee" | "Event staff" | "Administrator" | string,
) {
  await page.goto("/login");
  if (!live && accounts[role])
    await page.getByRole("button", { name: new RegExp("^" + role) }).click();
  else {
    await page
      .getByLabel("Email address")
      .fill((accounts[role] ?? role) + "@example.test");
    await page.getByLabel("Password", { exact: true }).fill("EcmsDemo-26!");
    await page.getByRole("button", { name: "Sign in", exact: true }).click();
  }
  await expect(page).not.toHaveURL(/\/login/);
}
async function openEvent(page: Page, name: string) {
  const scope = page.getByLabel("Registration window", { exact: true });
  if (await scope.count()) await scope.selectOption("");
  const search = page.getByPlaceholder("Search events");
  if (await search.count()) await search.fill(name);
  await page
    .getByRole("link")
    .filter({ has: page.getByRole("heading", { name, exact: true }) })
    .click();
}
async function reset(page: Page) {
  await page.getByRole("button", { name: "Reset demo", exact: true }).click();
  await page
    .getByRole("dialog")
    .getByRole("button", { name: "Reset demo", exact: true })
    .click();
  await expect(page).toHaveURL(/login/);
}
test("complete cross-role rehearsal, reservations, cancellation, attendance and notices", async ({
  page,
  context,
  browser,
}) => {
  const errors: string[] = [];
  page.on("pageerror", (e) => errors.push(e.message));
  await login(page, "Organizer");
  await openEvent(page, "Community Data Forum");
  await page
    .getByRole("button", { name: "Publish event", exact: true })
    .click();
  await expect(page.getByRole("alert")).toContainText(
    /Schedule (every|all) active session/,
  );
  await page.getByRole("link", { name: "Sessions & schedule" }).click();
  await page.getByRole("link", { name: "SQL Lab", exact: true }).click();
  await page
    .getByLabel("Room", { exact: true })
    .selectOption({ label: "Lab B · 24 places" });
  await page
    .getByLabel("Session start", { exact: true })
    .fill("2026-12-03T09:45");
  await page
    .getByLabel("Session end", { exact: true })
    .fill("2026-12-03T11:00");
  await page
    .getByLabel("Reservations close", { exact: true })
    .fill("2026-12-03T09:45");
  await page.getByRole("button", { name: "Save schedule" }).click();
  await expect(page.getByRole("alert")).toContainText(
    /occupied|overlapping allocation/i,
  );
  await page
    .getByLabel("Session start", { exact: true })
    .fill("2026-12-03T10:00");
  await page
    .getByLabel("Reservations close", { exact: true })
    .fill("2026-12-03T10:00");
  await page.getByRole("button", { name: "Save schedule" }).click();
  await page.getByLabel("Linh Nguyen").check();
  await page.getByRole("button", { name: "Save speakers" }).click();
  await expect(
    page.getByRole("status").filter({ hasText: "Speaker assignments saved" }),
  ).toBeVisible();
  await page.getByRole("button", { name: /10:15.*Data Studio/ }).click();
  await expect(page.getByLabel("Session title")).toHaveValue("Data Studio");
  await page.getByLabel("Linh Nguyen").check();
  await page.getByRole("button", { name: "Save speakers" }).click();
  await expect(page.getByRole("alert")).toContainText(
    /another session|overlapping session/,
  );
  await page.getByRole("button", { name: "Close session editor" }).click();
  await page.screenshot({
    path: "test-results/timetable-desktop.png",
    fullPage: true,
  });
  await page.getByRole("link", { name: "Overview", exact: true }).click();
  await page.getByRole("button", { name: "Publish event" }).click();
  await expect(page.getByText("Published", { exact: true })).toBeVisible();
  const attendee = await (live
    ? browser.newPage({
        baseURL: process.env.ECMS_WEB_ORIGIN ?? "http://127.0.0.1:5173",
      })
    : context.newPage());
  await login(attendee, "Attendee");
  await openEvent(attendee, "Community Data Forum");
  await attendee.getByRole("button", { name: "Register for event" }).click();
  const confirmation = attendee.getByRole("dialog", {
    name: "Registration confirmed",
  });
  await expect(confirmation.getByTestId("registration-qr")).toBeVisible();
  await expect(confirmation.locator("code")).toHaveText(
    /^[A-HJ-KM-NP-Z2-9]{5}-[A-HJ-KM-NP-Z2-9]{5}$/,
  );
  await confirmation
    .getByRole("button", { name: "Continue to programme" })
    .click();
  await expect(
    attendee.getByRole("link", { name: "View registration code" }),
  ).toBeVisible();
  const sql = attendee.getByRole("article").filter({
    has: attendee.getByRole("heading", { name: "SQL Lab", exact: true }),
  });
  const studio = attendee.getByRole("article").filter({
    has: attendee.getByRole("heading", { name: "Data Studio", exact: true }),
  });
  await sql
    .getByRole("button", { name: "Reserve session", exact: true })
    .click();
  await studio
    .getByRole("button", { name: "Reserve session", exact: true })
    .click();
  await expect(studio.getByRole("alert")).toContainText(
    "overlaps another reserved session",
  );
  await attendee
    .getByRole("link", { name: "My registrations", exact: true })
    .click();
  await expect(
    attendee.getByRole("link", { name: "SQL Lab", exact: true }),
  ).toBeVisible();
  const bao = await (live
    ? browser.newPage({
        baseURL: process.env.ECMS_WEB_ORIGIN ?? "http://127.0.0.1:5173",
      })
    : context.newPage());
  await login(bao, "bao");
  await openEvent(bao, "Community Data Forum");
  await bao.getByRole("button", { name: "Register for event" }).click();
  await bao
    .getByRole("dialog")
    .getByRole("button", { name: "Continue to programme" })
    .click();
  const fullSession = bao.getByRole("article").filter({
    has: bao.getByRole("heading", { name: "SQL Lab", exact: true }),
  });
  await fullSession.getByRole("button", { name: "Join waitlist" }).click();
  await expect(
    fullSession.getByText("Waitlisted", { exact: true }),
  ).toBeVisible();
  await fullSession.getByRole("button", { name: "Leave waitlist" }).click();
  await expect(
    fullSession.getByRole("button", { name: "Join waitlist" }),
  ).toBeVisible();
  await bao
    .getByRole("article")
    .filter({
      has: bao.getByRole("heading", { name: "Data Studio", exact: true }),
    })
    .getByRole("button", { name: "Reserve session", exact: true })
    .click();
  const anh = await (live
    ? browser.newPage({
        baseURL: process.env.ECMS_WEB_ORIGIN ?? "http://127.0.0.1:5173",
      })
    : context.newPage());
  await login(anh, "anh");
  await openEvent(anh, "Community Data Forum");
  await anh
    .getByRole("button", { name: "Join waitlist", exact: true })
    .first()
    .click();
  await expect(anh.getByText("Waitlisted", { exact: true })).toBeVisible();
  await anh
    .getByRole("link", { name: "My registrations", exact: true })
    .click();
  await expect(
    anh.getByRole("heading", { name: "Waitlists", exact: true }),
  ).toBeVisible();
  await bao.getByRole("link", { name: "View registration code" }).click();
  const oldCode = await bao.locator(".code-panel code").innerText();
  await bao
    .getByRole("button", { name: "Cancel registration", exact: true })
    .click();
  await bao
    .getByRole("dialog")
    .getByRole("button", { name: "Cancel registration", exact: true })
    .click();
  await expect(bao.locator(".code-panel")).toContainText(
    "Cancelled registration",
  );
  await bao.getByRole("link", { name: "Open event programme" }).click();
  await bao.getByRole("button", { name: "Register for event" }).click();
  await bao
    .getByRole("dialog")
    .getByRole("link", { name: "View my pass" })
    .click();
  await expect(bao.locator(".code-panel code")).not.toHaveText(oldCode);
  await attendee
    .getByRole("link", { name: "My registrations", exact: true })
    .click();
  await attendee
    .getByRole("link")
    .filter({ hasText: "Design Practice Day" })
    .click();
  const code = await attendee.locator(".code-panel code").innerText();
  const staff = await (live
    ? browser.newPage({
        baseURL: process.env.ECMS_WEB_ORIGIN ?? "http://127.0.0.1:5173",
      })
    : context.newPage());
  await login(staff, "Event staff");
  await openEvent(staff, "Design Practice Day");
  await staff
    .getByRole("link", { name: "Reserved session check-in", exact: true })
    .click();
  await staff
    .getByLabel("Select check-in session")
    .selectOption({ label: "Design Review · 10:30" });
  await staff.getByLabel("Registration code", { exact: true }).fill(code);
  await staff.getByRole("button", { name: "Check in attendee" }).click();
  await expect(staff.getByRole("alert")).toContainText("Record event check-in");
  await staff
    .getByRole("link", { name: "Event check-in", exact: true })
    .click();
  await expect(
    staff.getByRole("heading", { name: "Event check-in", exact: true }),
  ).toBeVisible();
  await staff.getByLabel("Registration code", { exact: true }).fill(code);
  await staff.getByRole("button", { name: "Check in attendee" }).click();
  await expect(
    staff.getByText("Check-in recorded", { exact: true }),
  ).toBeVisible();
  await staff
    .getByRole("link", { name: "Reserved session check-in", exact: true })
    .click();
  await staff
    .getByLabel("Select check-in session")
    .selectOption({ label: "Design Review · 10:30" });
  await staff.getByLabel("Registration code", { exact: true }).fill(code);
  await staff.getByRole("button", { name: "Check in attendee" }).click();
  await expect(
    staff.getByText("Check-in recorded", { exact: true }),
  ).toBeVisible();
  await staff.getByRole("button", { name: "Check in attendee" }).click();
  await expect(
    staff.getByText("Already checked in", { exact: true }),
  ).toBeVisible();
  await page.goto("/organizer/events");
  await openEvent(page, "Design Practice Day");
  await page.getByRole("link", { name: "Reports", exact: true }).click();
  await expect(page.locator(".report-metrics")).toContainText("66.7%");
  await expect(
    page.getByRole("row").filter({ hasText: "Design Review" }),
  ).toContainText("50%");
  await attendee
    .getByRole("link", { name: "Notifications", exact: true })
    .click();
  await expect(
    attendee.getByRole("heading", { name: "Session reserved", exact: true }),
  ).toBeVisible();
  await attendee.reload();
  await expect(
    attendee.getByRole("heading", { name: "Notifications", exact: true }),
  ).toBeVisible();
  if (!live) {
    await reset(page);
    await expect(attendee).toHaveURL(/login/);
  }
  expect(errors).toEqual([]);
});
test("new event, resource and session forms run through normal entry points", async ({
  page,
}) => {
  await login(page, "Organizer");
  await page.getByRole("link", { name: "Create event", exact: true }).click();
  await page.getByLabel("Event title").fill("Applied Learning Summit");
  await page.getByRole("button", { name: "Create draft" }).click();
  await expect(
    page.getByRole("heading", { name: "Applied Learning Summit" }),
  ).toBeVisible();
  await page.getByRole("link", { name: "Sessions & schedule" }).click();
  const timetable = page.getByRole("region", { name: "Room timetable" });
  const roomFilter = page.getByLabel("Schedule room", { exact: true });
  await expect(
    page.getByText("No scheduled sessions", { exact: true }),
  ).toBeVisible();
  await expect(timetable).toHaveCount(0);
  await expect(roomFilter).toBeDisabled();
  await page.getByRole("link", { name: "Add session" }).click();
  await page.getByLabel("Session title").fill("Opening conversation");
  await page.getByRole("button", { name: "Create session" }).click();
  const editorRoom = page.getByLabel("Room", { exact: true });
  await editorRoom.selectOption({ label: "Main Hall · 80 places" });
  await page.getByRole("button", { name: "Save schedule" }).click();
  await expect(
    page.getByRole("status").filter({ hasText: "Schedule saved" }),
  ).toBeVisible();
  await expect(roomFilter.locator("option")).toHaveText([
    "All rooms",
    "Main Hall",
  ]);
  await expect(timetable.getByText("Main Hall", { exact: true })).toBeVisible();
  await expect(timetable.getByText("Annex", { exact: false })).toHaveCount(0);
  await roomFilter.selectOption({ label: "Main Hall" });
  await editorRoom.selectOption({ label: "Lab B · 24 places" });
  await page.getByRole("button", { name: "Save schedule" }).click();
  await expect(roomFilter).toHaveValue("");
  await expect(roomFilter.locator("option")).toHaveText(["All rooms", "Lab B"]);
  await expect(timetable.getByText("Main Hall", { exact: true })).toHaveCount(
    0,
  );
  await expect(timetable.getByText("Lab B", { exact: true })).toBeVisible();
  await expect(
    timetable.getByRole("button", { name: /Opening conversation/ }),
  ).toBeVisible();
  await page.getByRole("link", { name: "Overview", exact: true }).click();
  await page.getByRole("button", { name: "Publish event" }).click();
  await expect(page.getByText("Published", { exact: true })).toBeVisible();
  await page.getByRole("link", { name: "Venues & rooms", exact: true }).click();
  await page.getByRole("link", { name: "Add venue" }).click();
  await page.getByLabel("Name", { exact: true }).fill("Garden Pavilion");
  await page.getByLabel("Address").fill("10 Garden Road");
  await page.getByRole("button", { name: "Save changes" }).click();
  await expect(
    page.getByRole("link", { name: "Garden Pavilion", exact: true }),
  ).toBeVisible();
});
test("administrator validates role changes and creates a usable account", async ({
  page,
}) => {
  await login(page, "Administrator");
  await page
    .getByRole("row")
    .filter({ hasText: "admin@example.test" })
    .getByRole("link", { name: "Edit" })
    .click();
  await page.getByLabel("Role", { exact: true }).selectOption("ATTENDEE");
  await page.getByRole("button", { name: "Save account" }).click();
  await expect(page.getByRole("alert")).toContainText(
    "Keep at least one active administrator",
  );
  await page.getByRole("button", { name: "Close editor" }).click();
  await page.getByRole("link", { name: "Create account" }).click();
  await page.getByLabel("Full name").fill("Test Operator");
  await page.getByLabel("Email address").fill("operator@example.test");
  await page.getByLabel("Role", { exact: true }).selectOption("STAFF");
  await page.getByLabel("Initial password").fill("DemoAccess99!");
  await page.getByRole("button", { name: "Save account" }).click();
  await expect(
    page.getByRole("row").filter({ hasText: "operator@example.test" }),
  ).toBeVisible();
  await page.getByRole("button", { name: "Sign out" }).click();
  await page.getByLabel("Email address").fill("operator@example.test");
  await page.getByLabel("Password", { exact: true }).fill("DemoAccess99!");
  await page.getByRole("button", { name: "Sign in", exact: true }).click();
  await expect(
    page.getByRole("heading", { name: "No assigned events" }),
  ).toBeVisible();
});
test("desktop and mobile layouts, keyboard access and accessibility", async ({
  page,
  browser,
}) => {
  await page.goto("/events");
  const catalog = await new AxeBuilder({ page }).analyze();
  expect(catalog.violations).toEqual([]);
  await page.screenshot({
    path: "test-results/discovery-desktop.png",
    fullPage: true,
  });
  await login(page, "Organizer");
  await openEvent(page, "Community Data Forum");
  await page.getByRole("link", { name: "Sessions & schedule" }).click();
  const schedule = await new AxeBuilder({ page }).analyze();
  expect(schedule.violations).toEqual([]);
  await page.getByRole("button", { name: "Agenda", exact: true }).click();
  await expect(
    page.getByRole("heading", { name: "Opening forum", exact: true }),
  ).toBeVisible();
  const attendeeContext = live
    ? await browser.newContext({ baseURL: page.url() })
    : null;
  const attendee = attendeeContext ? await attendeeContext.newPage() : page;
  await attendee.setViewportSize({ width: 390, height: 844 });
  await login(attendee, "Attendee");
  await openEvent(attendee, "Design Practice Day");
  await expect(
    attendee.getByRole("heading", { name: "Design Review" }),
  ).toBeVisible();
  expect(
    await attendee.evaluate(
      () => document.documentElement.scrollWidth <= innerWidth,
    ),
  ).toBe(true);
  const mobile = await new AxeBuilder({ page: attendee }).analyze();
  expect(mobile.violations).toEqual([]);
  await attendee.screenshot({
    path: "test-results/attendee-mobile.png",
    fullPage: true,
  });
  await attendee.setViewportSize({ width: 320, height: 720 });
  expect(
    await attendee.evaluate(
      () => document.documentElement.scrollWidth <= innerWidth,
    ),
  ).toBe(true);
  const desk = live
    ? await browser.newPage({
        baseURL: page.url(),
        viewport: { width: 320, height: 720 },
      })
    : attendee;
  await login(desk, "Event staff");
  await openEvent(desk, "Design Practice Day");
  await expect(
    desk.getByLabel("Registration code", { exact: true }),
  ).toBeVisible();
  expect(
    await desk.evaluate(
      () => document.documentElement.scrollWidth <= innerWidth,
    ),
  ).toBe(true);
  await desk.getByLabel("Registration code", { exact: true }).focus();
  await desk.keyboard.press("Tab");
  await expect(
    desk.getByRole("button", { name: "Check in attendee" }),
  ).toBeFocused();
});

test("lifecycle and assignment changes revalidate another tab", async ({
  page,
  context,
  browser,
}) => {
  await login(page, "Organizer");
  await openEvent(page, "Facilitator Exchange");
  await page.getByRole("button", { name: "Start event", exact: true }).click();
  await expect(page.getByText("Ongoing", { exact: true })).toBeVisible();
  await page.goto("/organizer/events");
  await openEvent(page, "Methods Retrospective");
  await page
    .getByRole("button", { name: "Complete event", exact: true })
    .click();
  await expect(page.getByText("Completed", { exact: true })).toBeVisible();
  const desk = await (live
    ? browser.newPage({
        baseURL: process.env.ECMS_WEB_ORIGIN ?? "http://127.0.0.1:5173",
      })
    : context.newPage());
  await login(desk, "Event staff");
  await openEvent(desk, "Design Practice Day");
  await expect(
    desk.getByLabel("Registration code", { exact: true }),
  ).toBeVisible();
  await page.goto("/organizer/events");
  await openEvent(page, "Design Practice Day");
  await page.getByRole("link", { name: "Staff", exact: true }).click();
  await page.getByRole("checkbox", { name: /Huy Pham/ }).uncheck();
  await page.getByRole("button", { name: "Save assignments" }).click();
  if (live) {
    await expect(
      page.getByRole("status").filter({ hasText: "Staff assignments updated" }),
    ).toBeVisible();
    await desk.reload();
  }
  await expect(desk.getByRole("alert")).toContainText(
    live ? /unavailable/i : "not currently assigned",
  );
  await expect(
    desk.getByLabel("Registration code", { exact: true }),
  ).toHaveCount(0);
});

test("subscriptions, history and access denial stay distinct", async ({
  page,
}) => {
  await login(page, "Attendee");
  await page
    .getByRole("link", { name: "My registrations", exact: true })
    .click();
  await page.getByRole("link", { name: "History", exact: true }).click();
  await expect(
    page.getByRole("link", { name: "Product Thinking Meetup", exact: true }),
  ).toBeVisible();
  await page.goto("/events");
  await openEvent(page, "Design Practice Day");
  await page
    .getByRole("button", {
      name: "Subscribe to Design Practice Day",
      exact: true,
    })
    .click();
  await page
    .getByRole("link", { name: "Subscribed events", exact: true })
    .click();
  await expect(
    page.getByRole("heading", { name: "Design Practice Day", exact: true }),
  ).toBeVisible();
  await page.goto("/admin/users");
  await expect(
    page.getByRole("heading", { name: "This page belongs to another role" }),
  ).toBeVisible();
});

test("organizer creates and edits rooms and speakers, then cancels an event", async ({
  page,
}) => {
  await login(page, "Organizer");
  await page.goto("/organizer/rooms");
  await page.getByRole("link", { name: "Add room", exact: true }).click();
  await page.getByLabel("Name", { exact: true }).fill("E2E rehearsal room");
  const venue = page.getByLabel("Venue", { exact: true });
  await expect(venue.locator("option").first()).toBeAttached();
  await venue.selectOption({ index: 0 });
  await page.getByLabel("Capacity", { exact: true }).fill("40");
  await page.getByRole("button", { name: "Save changes", exact: true }).click();
  await page
    .getByRole("link", { name: "E2E rehearsal room", exact: true })
    .click();
  await page.getByLabel("Capacity", { exact: true }).fill("45");
  await page.getByRole("button", { name: "Save changes", exact: true }).click();
  await expect(
    page.locator(".resource-row").filter({ hasText: "E2E rehearsal room" }),
  ).toContainText("45 places");
  await page.goto("/organizer/speakers");
  await page.getByRole("link", { name: "Add speaker", exact: true }).click();
  await page.getByLabel("Name", { exact: true }).fill("E2E speaker");
  await page.getByRole("button", { name: "Save changes", exact: true }).click();
  await page.getByRole("link", { name: "E2E speaker", exact: true }).click();
  await page.getByLabel("Biography").fill("An updated speaker biography");
  await page.getByRole("button", { name: "Save changes", exact: true }).click();
  await expect(
    page.locator(".resource-row").filter({ hasText: "E2E speaker" }),
  ).toContainText("An updated speaker biography");
  await page.goto("/organizer/events");
  await page.getByRole("link", { name: "Create event", exact: true }).click();
  await page.getByLabel("Event title").fill("E2E event to cancel");
  await page.getByRole("button", { name: "Create draft" }).click();
  await expect(
    page.getByRole("heading", { name: "E2E event to cancel", exact: true }),
  ).toBeVisible();
  const cancel = page.getByRole("button", {
    name: "Cancel event",
    exact: true,
  });
  await cancel.click();
  await page
    .getByRole("dialog")
    .getByRole("button", { name: "Cancel event", exact: true })
    .click();
  await expect(
    page.getByText("Cancelled", { exact: true }).first(),
  ).toBeVisible();
  await page.getByRole("button", { name: "Sign out", exact: true }).click();
  await page.goto("/events");
  await expect(
    page.getByRole("heading", { name: "E2E event to cancel", exact: true }),
  ).toHaveCount(0);
});
