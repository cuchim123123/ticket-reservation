import type { User } from "../contracts/types";
import type { State } from "./seed";
import { countEvent, countSession, ensure, requireRole } from "./rules";
import { overlap } from "../../shared/time";

export function activeWaitlist(s: State) {
  return (s.waitlist ?? []).filter((w) => {
    const user = s.users.find((u) => u.id === w.attendeeId);
    const event = s.events.find((e) => e.id === w.eventId);
    if (!event || user?.role !== "ATTENDEE" || !user.active) return false;
    const now = s.meta.now;
    if (!w.sessionId)
      return (
        event.status === "PUBLISHED" &&
        event.registrationOpensAt <= now &&
        now < event.registrationClosesAt
      );
    const session = s.sessions.find(
      (x) => x.id === w.sessionId && x.eventId === event.id,
    );
    return (
      session?.status === "SCHEDULED" &&
      session.mode === "RESERVATION_REQUIRED" &&
      ["PUBLISHED", "ONGOING"].includes(event.status) &&
      !!session.reservationOpensAt &&
      !!session.reservationClosesAt &&
      session.reservationOpensAt <= now &&
      now < session.reservationClosesAt &&
      s.registrations.some(
        (r) =>
          r.eventId === event.id &&
          r.attendeeId === w.attendeeId &&
          r.status === "CONFIRMED",
      )
    );
  });
}

export function changeWaitlist(
  s: State,
  user: User | null,
  eventId: string,
  sessionId: string | undefined,
  join: boolean,
) {
  requireRole(user, "ATTENDEE");
  const matches = (w: NonNullable<State["waitlist"]>[number]) =>
    w.eventId === eventId &&
    w.sessionId === sessionId &&
    w.attendeeId === user.id;
  if (!join) {
    s.waitlist = s.waitlist?.filter((w) => !matches(w));
    return;
  }
  const entries = s.waitlist ?? [];
  if (entries.some(matches)) return;
  const event = s.events.find((e) => e.id === eventId);
  const now = s.meta.now;
  const parent = s.registrations.find(
    (r) =>
      r.eventId === eventId &&
      r.attendeeId === user.id &&
      r.status === "CONFIRMED",
  );
  ensure(event, "NOT_FOUND", "Event unavailable.", 404);
  if (sessionId) {
    const session = s.sessions.find(
      (x) => x.id === sessionId && x.eventId === eventId,
    );
    ensure(
      session?.status === "SCHEDULED" &&
        session.mode === "RESERVATION_REQUIRED" &&
        ["PUBLISHED", "ONGOING"].includes(event.status) &&
        parent &&
        !!session.reservationOpensAt &&
        !!session.reservationClosesAt &&
        session.reservationOpensAt <= now &&
        now < session.reservationClosesAt,
      "NOT_ELIGIBLE",
      "A confirmed registration and an open session reservation window are required.",
    );
    const reservations = s.reservations.filter(
      (r) => r.registrationId === parent.id && r.status === "CONFIRMED",
    );
    ensure(
      !reservations.some((r) => r.sessionId === sessionId),
      "ALREADY_RESERVED",
      "You already reserved this session.",
    );
    ensure(
      !reservations.some((r) => {
        const other = s.sessions.find((x) => x.id === r.sessionId);
        return (
          other?.startsAt &&
          other.endsAt &&
          session.startsAt &&
          session.endsAt &&
          overlap(
            other.startsAt,
            other.endsAt,
            session.startsAt,
            session.endsAt,
          )
        );
      }),
      "PERSONAL_SCHEDULE_CONFLICT",
      "This overlaps another reserved session.",
    );
    ensure(
      countSession(s, sessionId) >= session.capacity,
      "PLACE_AVAILABLE",
      "A place is available. Reserve the session.",
    );
  } else {
    ensure(
      event.status === "PUBLISHED" &&
        event.registrationOpensAt <= now &&
        now < event.registrationClosesAt &&
        !parent,
      "NOT_ELIGIBLE",
      "The event must be accepting registrations.",
    );
    ensure(
      countEvent(s, eventId) >= event.capacity,
      "PLACE_AVAILABLE",
      "A place is available. Register for the event.",
    );
  }
  s.waitlist = [
    ...entries,
    { eventId, sessionId, attendeeId: user.id, joinedAt: now },
  ];
}
