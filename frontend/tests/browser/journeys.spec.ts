import { test, expect, type Page } from "@playwright/test";
import AxeBuilder from "@axe-core/playwright";
async function login(
  page: Page,
  role: "Organizer" | "Attendee" | "Event staff" | "Administrator" | string,
) {
  await page.goto("/login");
  if (["Organizer", "Attendee", "Event staff", "Administrator"].includes(role))
    await page.getByRole("button", { name: new RegExp("^" + role) }).click();
  else {
    await page.getByLabel("Email address").fill(role + "@example.test");
    await page.getByLabel("Password", { exact: true }).fill("EcmsDemo-26!");
    await page.getByRole("button", { name: "Sign in", exact: true }).click();
  }
  await expect(page).not.toHaveURL(/\/login/);
}
async function openEvent(page: Page, name: string) {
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
}) => {
  const errors: string[] = [];
  page.on("pageerror", (e) => errors.push(e.message));
  await login(page, "Organizer");
  await openEvent(page, "Community Data Forum");
  await page
    .getByRole("button", { name: "Publish event", exact: true })
    .click();
  await expect(page.getByRole("alert")).toContainText(
    "Schedule every active session",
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
  await expect(page.getByRole("alert")).toContainText("Lab B is occupied");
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
  await expect(page.getByRole("alert")).toContainText("another session");
  await page.getByRole("button", { name: "Close session editor" }).click();
  await page.screenshot({
    path: "test-results/timetable-desktop.png",
    fullPage: true,
  });
  await page.getByRole("link", { name: "Overview", exact: true }).click();
  await page.getByRole("button", { name: "Publish event" }).click();
  await expect(page.getByText("Published", { exact: true })).toBeVisible();
  const attendee = await context.newPage();
  await login(attendee, "Attendee");
  await openEvent(attendee, "Community Data Forum");
  await attendee.getByRole("button", { name: "Register for event" }).click();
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
  await studio.getByRole("button", { name: "Save to agenda" }).click();
  await attendee
    .getByRole("link", { name: "Personal agenda", exact: true })
    .click();
  await expect(
    attendee.getByRole("heading", { name: "SQL Lab", exact: true }),
  ).toBeVisible();
  await expect(
    attendee.getByRole("heading", { name: "Data Studio", exact: true }),
  ).toBeVisible();
  const bao = await context.newPage();
  await login(bao, "bao");
  await openEvent(bao, "Community Data Forum");
  await bao.getByRole("button", { name: "Register for event" }).click();
  await bao
    .getByRole("article")
    .filter({ has: bao.getByRole("heading", { name: "SQL Lab", exact: true }) })
    .getByRole("button", { name: "Reserve session", exact: true })
    .click();
  await expect(bao.getByRole("alert")).toContainText("All places");
  await bao
    .getByRole("article")
    .filter({
      has: bao.getByRole("heading", { name: "Data Studio", exact: true }),
    })
    .getByRole("button", { name: "Reserve session", exact: true })
    .click();
  const anh = await context.newPage();
  await login(anh, "anh");
  await openEvent(anh, "Community Data Forum");
  await anh.getByRole("button", { name: "Register for event" }).click();
  await expect(anh.getByRole("alert")).toContainText(
    "reached registration capacity",
  );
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
  await bao.getByRole("link", { name: "View registration code" }).click();
  await expect(bao.locator(".code-panel code")).not.toHaveText(oldCode);
  await attendee
    .getByRole("link", { name: "My registrations", exact: true })
    .click();
  await attendee
    .getByRole("link")
    .filter({ hasText: "Design Practice Day" })
    .click();
  const code = await attendee.locator(".code-panel code").innerText();
  const staff = await context.newPage();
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
  await reset(page);
  await expect(attendee).toHaveURL(/login/);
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
  await page.getByRole("link", { name: "Add session" }).click();
  await page.getByLabel("Session title").fill("Opening conversation");
  await page.getByRole("button", { name: "Create session" }).click();
  await page.getByRole("button", { name: "Save schedule" }).click();
  await expect(
    page.getByRole("status").filter({ hasText: "Schedule saved" }),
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
  await page.setViewportSize({ width: 390, height: 844 });
  await login(page, "Attendee");
  await openEvent(page, "Design Practice Day");
  await expect(
    page.getByRole("heading", { name: "Design Review" }),
  ).toBeVisible();
  expect(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= innerWidth,
    ),
  ).toBe(true);
  const mobile = await new AxeBuilder({ page }).analyze();
  expect(mobile.violations).toEqual([]);
  await page.screenshot({
    path: "test-results/attendee-mobile.png",
    fullPage: true,
  });
  await page.setViewportSize({ width: 320, height: 720 });
  expect(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= innerWidth,
    ),
  ).toBe(true);
  await login(page, "Event staff");
  await openEvent(page, "Design Practice Day");
  await expect(
    page.getByLabel("Registration code", { exact: true }),
  ).toBeVisible();
  expect(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= innerWidth,
    ),
  ).toBe(true);
  await page.getByLabel("Registration code", { exact: true }).focus();
  await page.keyboard.press("Tab");
  await expect(
    page.getByRole("button", { name: "Check in attendee" }),
  ).toBeFocused();
});

test("lifecycle and assignment changes revalidate another tab", async ({
  page,
  context,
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
  const desk = await context.newPage();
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
  await expect(desk.getByRole("alert")).toContainText("not currently assigned");
  await expect(
    desk.getByLabel("Registration code", { exact: true }),
  ).toHaveCount(0);
});

test("history, bookmarks, read notifications and access denial remain distinct", async ({
  page,
}) => {
  await login(page, "Attendee");
  await page
    .getByRole("link", { name: "My registrations", exact: true })
    .click();
  await page
    .getByRole("link")
    .filter({ hasText: "Product Thinking Meetup" })
    .click();
  await expect(page.locator(".code-panel")).toContainText(
    "Cancelled registration",
  );
  await expect(page.locator(".code-panel code")).toHaveCount(0);
  await page.goto("/events");
  await openEvent(page, "Design Practice Day");
  const opening = page
    .getByRole("article")
    .filter({
      has: page.getByRole("heading", {
        name: "Opening perspectives",
        exact: true,
      }),
    });
  await opening
    .getByRole("button", { name: "Save to agenda", exact: true })
    .click();
  await page
    .getByRole("link", { name: "Personal agenda", exact: true })
    .click();
  await expect(
    page.getByRole("heading", { name: "Opening perspectives" }),
  ).toBeVisible();
  await expect(
    page.getByRole("heading", { name: "Design Review" }),
  ).toBeVisible();
  await page.getByRole("link", { name: "Notifications", exact: true }).click();
  await page.getByLabel("Unread only").check();
  await page.getByRole("button", { name: "Mark as read", exact: true }).click();
  await expect(
    page.getByRole("heading", { name: "You’re all caught up" }),
  ).toBeVisible();
  await page.goto("/admin/users");
  await expect(
    page.getByRole("heading", { name: "This page belongs to another role" }),
  ).toBeVisible();
});
