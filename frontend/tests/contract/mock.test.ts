import { beforeEach, describe, expect, it } from "vitest";
import { createMockApi } from "../../src/api/mock/adapter";
import { resetStore, transaction } from "../../src/api/mock/storage";
import { at, demoPassword, uid } from "../../src/api/mock/seed";
import { localInput, toInstant, overlap } from "../../src/shared/time";
function memory() {
  const map = new Map<string, string>();
  return {
    getItem: (k: string) => map.get(k) ?? null,
    setItem: (k: string, v: string) => {
      map.set(k, v);
    },
    removeItem: (k: string) => {
      map.delete(k);
    },
  };
}
async function as(name: string) {
  const api = createMockApi(memory());
  await api.command("login", {
    email: name + "@example.test",
    password: demoPassword,
  });
  return api;
}
async function published() {
  const org = await as("lan");
  await org.command("schedule", {
    eventId: uid(101),
    id: uid(203),
    data: {
      roomId: uid(22),
      startsAt: at(3, 10),
      endsAt: at(3, 11),
      reservationOpensAt: at(-2, 9),
      reservationClosesAt: at(3, 10),
    },
  });
  await org.command("lifecycle", { id: uid(101), action: "publish" });
  return org;
}
beforeEach(async () => {
  await resetStore();
});
describe("stateful adapter contracts · FR-01–23", () => {
  it("TC01 current role and private query boundaries are rechecked", async () => {
    const anon = createMockApi(memory());
    expect(await anon.read("me")).toBeNull();
    await expect(anon.read("users")).rejects.toMatchObject({ status: 401 });
    const attendee = await as("mai");
    await expect(
      attendee.read("workspace", { id: uid(101) }),
    ).rejects.toMatchObject({ status: 403 });
    await expect(
      attendee.read("event", { id: uid(101) }),
    ).rejects.toMatchObject({ status: 404 });
    await attendee.command("logout", {});
    expect(await attendee.read("me")).toBeNull();
  });
  it("TC02 protects the last admin, dependencies and normalized email", async () => {
    const admin = await as("admin"),
      users = await admin.read("users");
    await expect(
      admin.command("saveUser", {
        id: uid(1),
        data: { ...users[0]!, role: "ATTENDEE" },
      }),
    ).rejects.toMatchObject({ code: "LAST_ADMIN" });
    await expect(
      admin.command("saveUser", {
        id: uid(2),
        data: { ...users[1]!, active: false },
      }),
    ).rejects.toMatchObject({ code: "ACTIVE_REFERENCES" });
    await expect(
      admin.command("saveUser", {
        data: {
          displayName: "New",
          email: " LAN@example.test ",
          role: "STAFF",
          active: true,
          password: demoPassword,
        },
      }),
    ).rejects.toMatchObject({ code: "DUPLICATE_EMAIL" });
    const created = await admin.command("saveUser", {
      data: {
        displayName: "New Staff",
        email: "new@example.test",
        role: "STAFF",
        active: true,
        password: demoPassword,
      },
    });
    await expect((await as("new")).read("me")).resolves.toMatchObject({
      id: created.id,
    });
  });
  it("TC03/04 prevent invalid resource changes including running allocations", async () => {
    const org = await as("lan"),
      resources = await org.read("resources");
    await expect(
      org.command("saveVenue", {
        id: uid(11),
        data: { ...resources.venues[0]!, active: false },
      }),
    ).rejects.toMatchObject({ code: "ACTIVE_REFERENCES" });
    await expect(
      org.command("saveRoom", {
        id: uid(22),
        data: { ...resources.rooms[1]!, capacity: 1 },
      }),
    ).rejects.toMatchObject({ code: "ACTIVE_REFERENCES" });
    await expect(
      org.command("saveSpeaker", {
        id: uid(32),
        data: { ...resources.speakers[1]!, active: false },
      }),
    ).rejects.toMatchObject({ code: "ACTIVE_REFERENCES" });
    const v = await org.command("saveVenue", {
      data: { name: "New Venue", address: "", active: false },
    });
    await expect(
      org.command("saveRoom", {
        data: { name: "New Room", venueId: v.id, capacity: 10, active: true },
      }),
    ).rejects.toMatchObject({ code: "NOT_ELIGIBLE" });
  });
  it("TC05/06 creates event and draft, guards invalid windows and interval edits", async () => {
    const org = await as("lan"),
      e = (await org.read("workspace", { id: uid(101) })).event;
    await expect(
      org.command("saveEvent", {
        data: { ...e, cancellationDeadline: at(4, 9) },
      }),
    ).rejects.toMatchObject({ status: 422 });
    const created = await org.command("saveEvent", {
      data: { ...e, title: "New conference" },
    });
    const session = await org.command("saveSession", {
      eventId: created.id,
      data: {
        title: "New session",
        description: "",
        mode: "OPEN",
        capacity: 10,
      },
    });
    expect(
      (await org.read("workspace", { id: created.id })).sessions[0],
    ).toMatchObject({ id: session.id, status: "DRAFT" });
    await expect(
      org.command("saveEvent", { id: e.id, data: { ...e, endsAt: at(3, 10) } }),
    ).rejects.toMatchObject({ status: 422 });
  });
  it("TC07/08 rejects cross-event room/speaker conflicts, permits adjacency and atomic assignment", async () => {
    const org = await as("lan"),
      data = {
        roomId: uid(22),
        startsAt: at(3, 9, 45),
        endsAt: at(3, 11),
        reservationOpensAt: at(-2, 9),
        reservationClosesAt: at(3, 9, 45),
      };
    await expect(
      org.command("schedule", { eventId: uid(101), id: uid(203), data }),
    ).rejects.toMatchObject({ code: "ROOM_CONFLICT" });
    expect(
      (await org.read("workspace", { id: uid(101) })).sessions.find(
        (x) => x.id === uid(203),
      )?.status,
    ).toBe("DRAFT");
    await org.command("schedule", {
      eventId: uid(101),
      id: uid(203),
      data: { ...data, startsAt: at(3, 10), reservationClosesAt: at(3, 10) },
    });
    await org.command("speakers", {
      eventId: uid(101),
      id: uid(203),
      speakerIds: [uid(31)],
    });
    await expect(
      org.command("speakers", {
        eventId: uid(101),
        id: uid(202),
        speakerIds: [uid(31)],
      }),
    ).rejects.toMatchObject({ code: "SPEAKER_CONFLICT" });
    expect(
      (await org.read("workspace", { id: uid(101) })).sessions.find(
        (x) => x.id === uid(202),
      )?.speakerIds,
    ).toEqual([uid(32)]);
  });
  it("TC09/11 publication changes public discovery and protects private data", async () => {
    const org = await as("lan");
    await expect(
      org.command("lifecycle", { id: uid(101), action: "publish" }),
    ).rejects.toMatchObject({ code: "INVALID_STATE" });
    await published();
    const anon = createMockApi(memory()),
      data = await anon.read("event", { id: uid(101) });
    expect(
      (await anon.read("events")).some((x) => x.event.id === uid(101)),
    ).toBe(true);
    expect(JSON.stringify(data)).not.toMatch(/password|code|attendeeId/);
    const added = await org.command("saveSession", {
      eventId: uid(101),
      data: { title: "Later", description: "", mode: "OPEN", capacity: 5 },
    });
    expect(
      (await anon.read("event", { id: uid(101) })).sessions.some(
        (x) => x.id === added.id,
      ),
    ).toBe(false);
    await expect(
      org.command("saveSession", {
        eventId: uid(101),
        id: uid(201),
        data: {
          title: "Opening",
          description: "",
          mode: "RESERVATION_REQUIRED",
          capacity: 60,
        },
      }),
    ).rejects.toMatchObject({ code: "INVALID_STATE" });
  });
  it("TC12/14 final capacities, duplicate and overlapping reservations", async () => {
    await published();
    const mai = await as("mai"),
      bao = await as("bao"),
      anh = await as("anh");
    await mai.command("register", { eventId: uid(101) });
    await expect(
      mai.command("register", { eventId: uid(101) }),
    ).rejects.toMatchObject({ code: "ALREADY_REGISTERED" });
    await bao.command("register", { eventId: uid(101) });
    await expect(
      anh.command("register", { eventId: uid(101) }),
    ).rejects.toMatchObject({ code: "EVENT_FULL" });
    await mai.command("reserve", { eventId: uid(101), sessionId: uid(203) });
    await expect(
      mai.command("reserve", { eventId: uid(101), sessionId: uid(203) }),
    ).rejects.toMatchObject({ code: "ALREADY_RESERVED" });
    await expect(
      bao.command("reserve", { eventId: uid(101), sessionId: uid(203) }),
    ).rejects.toMatchObject({ code: "SESSION_FULL" });
    await expect(
      mai.command("reserve", { eventId: uid(101), sessionId: uid(202) }),
    ).rejects.toMatchObject({ code: "PERSONAL_SCHEDULE_CONFLICT" });
    await expect(
      mai.command("reserve", { eventId: uid(101), sessionId: uid(201) }),
    ).rejects.toMatchObject({ code: "NOT_ELIGIBLE" });
  });
  it("TC13/15/16 cancellation releases seats and creates fresh IDs/codes", async () => {
    await published();
    const api = await as("mai"),
      r = await api.command("register", { eventId: uid(101) });
    const booking = await api.command("reserve", {
      eventId: uid(101),
      sessionId: uid(203),
    });
    await api.command("cancelReservation", { id: booking.id });
    await api.command("cancelReservation", { id: booking.id });
    const code = (await api.read("my")).registrations.find(
      (x) => x.id === r.id,
    )?.code;
    await api.command("cancelRegistration", r);
    await api.command("cancelRegistration", r);
    expect((await api.read("inbox")).items).toHaveLength(0);
    const next = await api.command("register", { eventId: uid(101) });
    const mine = await api.read("my");
    expect(next.id).not.toBe(r.id);
    expect(mine.registrations.find((x) => x.id === next.id)?.code).not.toBe(
      code,
    );
    expect(mine.bookmarks).toHaveLength(0);
  });
  it("TC17/23 assignment replacement changes reads and writes for existing sessions", async () => {
    const org = await as("lan"),
      staff = await as("desk");
    expect(
      (await staff.read("participants", { id: uid(102) })).registrations,
    ).toHaveLength(4);
    await org.command("staff", { eventId: uid(102), staffIds: [] });
    expect(await staff.read("assigned")).toHaveLength(0);
    await expect(
      staff.read("participants", { id: uid(102) }),
    ).rejects.toMatchObject({ code: "FORBIDDEN" });
    await expect(
      staff.command("checkIn", { eventId: uid(102), code: "EC-301-K7M" }),
    ).rejects.toMatchObject({ code: "FORBIDDEN" });
  });
  it("TC18/19/20 event and reserved attendance return immutable repeats and report correctly", async () => {
    const desk = await as("desk"),
      org = await as("lan");
    await expect(
      desk.command("checkIn", {
        eventId: uid(102),
        sessionId: uid(205),
        code: "EC-301-K7M",
      }),
    ).rejects.toMatchObject({ code: "EVENT_CHECK_IN_REQUIRED" });
    await desk.command("checkIn", { eventId: uid(102), code: "EC-301-K7M" });
    const first = await desk.command("checkIn", {
      eventId: uid(102),
      sessionId: uid(205),
      code: "EC-301-K7M",
    });
    await transaction((s) => {
      s.meta.now = at(1, 17);
    });
    expect(
      await desk.command("checkIn", {
        eventId: uid(102),
        sessionId: uid(205),
        code: "EC-301-K7M",
      }),
    ).toEqual({ ...first, outcome: "EXISTING" });
    const report = await org.read("report", { id: uid(102) });
    expect(report).toMatchObject({
      confirmed: 3,
      cancelled: 1,
      checkedIn: 2,
      rate: 2 / 3,
    });
    expect(
      report.sessions.find((x) => x.session.id === uid(205))?.counts,
    ).toMatchObject({ confirmed: 2, checkedIn: 1, rate: 0.5 });
    expect(report.sessions.find((x) => x.mode === "OPEN")?.counts).toBeNull();
  });
  it("TC20 missed-start completion and temporal boundaries use the fixture clock", async () => {
    const org = await published(),
      mai = await as("mai");
    await transaction((s) => {
      s.meta.now = at(3, 8);
    });
    await expect(
      mai.command("register", { eventId: uid(101) }),
    ).rejects.toMatchObject({ code: "REGISTRATION_CLOSED" });
    await transaction((s) => {
      s.meta.now = at(3, 16);
    });
    await org.command("lifecycle", { id: uid(101), action: "complete" });
    expect((await org.read("workspace", { id: uid(101) })).event.status).toBe(
      "COMPLETED",
    );
    expect((await org.read("report", { id: uid(104) })).rate).toBeNull();
  });
  it("TC10 cancellation preserves historical data and attendance", async () => {
    const org = await published(),
      mai = await as("mai");
    const r = await mai.command("register", { eventId: uid(101) });
    await mai.command("reserve", { eventId: uid(101), sessionId: uid(203) });
    await transaction((s) => {
      s.meta.now = at(3, 8, 45);
      s.assignments.push({ eventId: uid(101), userId: uid(4) });
    });
    const desk = await as("desk");
    await desk.command("checkIn", {
      eventId: uid(101),
      code: (await mai.read("my")).registrations.find((x) => x.id === r.id)!
        .code,
    });
    await org.command("lifecycle", { id: uid(101), action: "cancel" });
    const historical = await mai.read("my");
    expect(historical.registrations.find((x) => x.id === r.id)).toMatchObject({
      status: "CANCELLED",
      code: "",
      attendance: { checkedInAt: at(3, 8, 45) },
    });
    expect(
      historical.reservations.find((x) => x.eventId === uid(101))?.status,
    ).toBe("CANCELLED");
    expect((await org.read("report", { id: uid(101) })).checkedIn).toBe(1);
  });
  it("TC22 cancellation notifications are scoped and marking read is stable", async () => {
    await published();
    const org = await as("lan");
    const mai = await as("mai");
    const bao = await as("bao");
    await mai.command("changeSubscription", {
      eventId: uid(101),
      remove: false,
    });
    await org.command("lifecycle", { id: uid(101), action: "cancel" });
    const n = (await mai.read("inbox")).items[0]!;
    expect(n.type).toBe("EVENT_CANCELLED");
    await bao.command("readNotices", { ids: [n.id] });
    expect((await mai.read("unreadNotices")).unreadCount).toBe(1);
    await mai.command("readNotices", { ids: [n.id] });
    await transaction((s) => {
      s.meta.now = at(1, 11);
    });
    await mai.command("readNotices", { ids: [n.id] });
    expect((await mai.read("inbox")).items[0]!.readAt).toBe(at(1, 10, 10));
  });
  it("two adapter clients share state and final-seat simulations serialize", async () => {
    await published();
    const a = await as("mai"),
      b = await as("bao");
    await a.command("register", { eventId: uid(101) });
    await b.command("register", { eventId: uid(101) });
    const result = await Promise.allSettled([
      a.command("reserve", { eventId: uid(101), sessionId: uid(203) }),
      b.command("reserve", { eventId: uid(101), sessionId: uid(203) }),
    ]);
    expect(result.filter((x) => x.status === "fulfilled")).toHaveLength(1);
  });
  it("reset invalidates old identities and restores deterministic data", async () => {
    const api = await as("lan");
    await published();
    await resetStore();
    expect(await api.read("me")).toBeNull();
    await expect(api.read("owned")).rejects.toMatchObject({ status: 401 });
    expect((await api.read("events")).map((x) => x.event.title)).not.toContain(
      "Community Data Forum",
    );
  });
});
describe("time and interval units", () => {
  it("round trips event-zone inputs and rejects DST gaps/overlaps", () => {
    expect(localInput(at(1, 10, 10))).toBe("2026-12-01T10:10");
    expect(toInstant("2026-12-01T10:10", "Asia/Ho_Chi_Minh")).toBe(
      at(1, 10, 10),
    );
    expect(() => toInstant("2026-03-08T02:30", "America/New_York")).toThrow();
    expect(() => toInstant("2026-11-01T01:30", "America/New_York")).toThrow();
  });
  it("adjacent half-open intervals do not overlap", () => {
    expect(overlap(at(1, 9), at(1, 10), at(1, 10), at(1, 11))).toBe(false);
    expect(overlap(at(1, 9), at(1, 10, 1), at(1, 10), at(1, 11))).toBe(true);
  });
});
