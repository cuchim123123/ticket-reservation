import type { State } from "./seed";
import type { User, CheckInResult } from "../contracts/types";
import {
  ensure,
  requireRole,
  find,
  nextId,
  confirmed,
  countEvent,
  countSession,
  checkWindow,
  cancelChildren,
  operator,
  requireNoSessionOverlap,
} from "./rules";
import { overlap } from "../../shared/time";
export function register(s: State, user: User | null, eventId: string) {
  requireRole(user, "ATTENDEE");
  const e = find(s.events, eventId);
  ensure(
    e.status === "PUBLISHED",
    "NOT_ELIGIBLE",
    "This event is not accepting registrations.",
  );
  checkWindow(
    s.meta.now,
    e.registrationOpensAt,
    e.registrationClosesAt,
    "REGISTRATION_CLOSED",
    "Event registration is outside its opening window.",
  );
  ensure(
    !confirmed(s.registrations).some(
      (x) => x.eventId === eventId && x.attendeeId === user.id,
    ),
    "ALREADY_REGISTERED",
    "You are already registered. Open My registrations to view your code.",
  );
  ensure(
    countEvent(s, eventId) < e.capacity,
    "EVENT_FULL",
    "This event has reached registration capacity.",
  );
  const id = nextId(s);
  const alphabet = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
  let code: string;
  do {
    const letters = Array.from(
      crypto.getRandomValues(new Uint8Array(10)),
      (n) => alphabet[n % alphabet.length],
    ).join("");
    code = letters.slice(0, 5) + "-" + letters.slice(5);
  } while (s.registrations.some((r) => r.code === code));
  s.waitlist = s.waitlist?.filter(
    (w) => w.eventId !== eventId || w.attendeeId !== user.id,
  );
  s.registrations.push({
    id,
    eventId,
    attendeeId: user.id,
    status: "CONFIRMED",
    code,
    registeredAt: s.meta.now,
    cancelledAt: null,
    attendance: null,
  });
  const registeredEvents = new Set(
    confirmed(s.registrations)
      .filter((r) => r.attendeeId === user.id)
      .map((r) => r.eventId),
  );
  const conflicts = s.events
    .filter(
      (other) =>
        other.id !== e.id &&
        other.status !== "CANCELLED" &&
        registeredEvents.has(other.id) &&
        overlap(e.startsAt, e.endsAt, other.startsAt, other.endsAt),
    )
    .sort(
      (a, b) =>
        Date.parse(a.startsAt) - Date.parse(b.startsAt) ||
        a.id.localeCompare(b.id),
    )
    .map(({ id, title, startsAt, endsAt, timezone }) => ({
      id,
      title,
      startsAt,
      endsAt,
      timezone,
    }));
  return { id, code, conflicts };
}
export function reserve(
  s: State,
  user: User | null,
  eventId: string,
  sessionId: string,
) {
  requireRole(user, "ATTENDEE");
  const e = find(s.events, eventId),
    session = find(s.sessions, sessionId);
  const parent = confirmed(s.registrations).find(
    (x) => x.eventId === eventId && x.attendeeId === user.id,
  );
  ensure(
    parent && session.eventId === eventId,
    "NOT_ELIGIBLE",
    "A confirmed registration for the same event is required.",
  );
  ensure(
    ["PUBLISHED", "ONGOING"].includes(e.status) &&
      session.status === "SCHEDULED" &&
      session.mode === "RESERVATION_REQUIRED" &&
      session.startsAt &&
      s.meta.now < session.startsAt,
    "NOT_ELIGIBLE",
    "Only future scheduled reserved sessions accept reservations.",
  );
  checkWindow(
    s.meta.now,
    session.reservationOpensAt!,
    session.reservationClosesAt!,
    "RESERVATION_CLOSED",
    "Session reservations are outside their opening window.",
  );
  const active = confirmed(s.reservations).filter(
    (x) => x.registrationId === parent.id,
  );
  ensure(
    !active.some((x) => x.sessionId === sessionId),
    "ALREADY_RESERVED",
    "You already have a reservation for this session.",
  );
  requireNoSessionOverlap(s, user.id, session);
  ensure(
    countSession(s, sessionId) < session.capacity,
    "SESSION_FULL",
    "All places for this session are reserved.",
  );
  const id = nextId(s);
  s.waitlist = s.waitlist?.filter(
    (w) => w.sessionId !== sessionId || w.attendeeId !== user.id,
  );
  s.reservations.push({
    id,
    eventId,
    sessionId,
    registrationId: parent.id,
    status: "CONFIRMED",
    reservedAt: s.meta.now,
    cancelledAt: null,
    attendance: null,
  });
  return { id };
}
export function cancelRegistration(s: State, user: User | null, id: string) {
  requireRole(user, "ATTENDEE");
  const r = find(s.registrations, id);
  ensure(
    r.attendeeId === user.id,
    "NOT_FOUND",
    "Registration unavailable.",
    404,
  );
  if (r.status === "CANCELLED") return { id };
  const e = find(s.events, r.eventId);
  ensure(
    s.meta.now < e.cancellationDeadline &&
      !r.attendance &&
      e.status === "PUBLISHED",
    "CANCELLATION_CLOSED",
    "Cancellation is closed or you have already checked in.",
  );
  r.status = "CANCELLED";
  r.cancelledAt = s.meta.now;
  cancelChildren(s, id);
  return { id };
}
export function cancelReservation(s: State, user: User | null, id: string) {
  requireRole(user, "ATTENDEE");
  const r = find(s.reservations, id),
    parent = find(s.registrations, r.registrationId);
  ensure(
    parent.attendeeId === user.id,
    "NOT_FOUND",
    "Reservation unavailable.",
    404,
  );
  if (r.status === "CANCELLED") return { id };
  const session = find(s.sessions, r.sessionId);
  ensure(
    session.startsAt && s.meta.now < session.startsAt && !r.attendance,
    "CANCELLATION_CLOSED",
    "Session cancellation closes at session start or check-in.",
  );
  r.status = "CANCELLED";
  r.cancelledAt = s.meta.now;
  return { id };
}
export function checkIn(
  s: State,
  user: User | null,
  eventId: string,
  sessionId: string | undefined,
  code: string,
): CheckInResult {
  const e = operator(s, user, eventId, true);
  const r = s.registrations.find(
    (x) => x.eventId === eventId && x.code === code.trim(),
  );
  ensure(
    r && r.status === "CONFIRMED",
    "INVALID_CODE",
    "This code has no confirmed registration for the selected event.",
  );
  let attendance = r.attendance;
  let reservationId: string | undefined;
  if (sessionId) {
    const session = find(s.sessions, sessionId);
    ensure(
      session.eventId === eventId &&
        session.status === "SCHEDULED" &&
        session.mode === "RESERVATION_REQUIRED",
      "NOT_ELIGIBLE",
      "Choose a scheduled reserved session in this event.",
    );
    const reserved = confirmed(s.reservations).find(
      (x) => x.registrationId === r.id && x.sessionId === sessionId,
    );
    ensure(
      reserved,
      "NOT_ELIGIBLE",
      "This attendee has no confirmed reservation for this session.",
    );
    ensure(
      r.attendance,
      "EVENT_CHECK_IN_REQUIRED",
      "Record event check-in before session check-in.",
    );
    reservationId = reserved.id;
    attendance = reserved.attendance;
    if (!attendance) {
      ensure(
        ["PUBLISHED", "ONGOING"].includes(e.status),
        "INVALID_STATE",
        "New attendance requires a published or ongoing event.",
      );
      checkWindow(
        s.meta.now,
        new Date(Date.parse(session.startsAt!) - 1800000).toISOString(),
        session.endsAt!,
        "CHECK_IN_WINDOW_CLOSED",
        "New session check-in is outside its admission window.",
      );
      reserved.attendance = { checkedInAt: s.meta.now, staffId: user!.id };
    }
  } else if (!attendance) {
    ensure(
      ["PUBLISHED", "ONGOING"].includes(e.status),
      "INVALID_STATE",
      "New attendance requires a published or ongoing event.",
    );
    checkWindow(
      s.meta.now,
      new Date(Date.parse(e.startsAt) - 1800000).toISOString(),
      e.endsAt,
      "CHECK_IN_WINDOW_CLOSED",
      "New event check-in is outside its admission window.",
    );
    r.attendance = { checkedInAt: s.meta.now, staffId: user!.id };
  }
  return {
    outcome: attendance ? "EXISTING" : "RECORDED",
    checkedInAt: attendance?.checkedInAt ?? s.meta.now,
    displayName: find(s.users, r.attendeeId).displayName,
    registrationId: r.id,
    reservationId,
  };
}
