import {
  ApiError,
  eventTypes,
  type Event,
  type Session,
  type User,
  type EventInput,
} from "../contracts/types";
import { overlap } from "../../shared/time";
import type { State } from "./seed";
export const fail = (code: string, message: string, status = 409): never => {
  throw new ApiError(code, message, status);
};
export function ensure(
  test: unknown,
  code: string,
  message: string,
  status = 409,
): asserts test {
  if (!test) fail(code, message, status);
}
export function find<T extends { id: string }>(
  items: T[],
  id: string | undefined,
): T {
  const item = items.find((x) => x.id === id);
  ensure(
    item,
    "NOT_FOUND",
    "This item is unavailable or you no longer have access.",
    404,
  );
  return item;
}
export const publicEvent = (e: Event) =>
  ["PUBLISHED", "ONGOING", "COMPLETED"].includes(e.status);
export const terminal = (e: Event) =>
  ["COMPLETED", "CANCELLED"].includes(e.status);
export const confirmed = <T extends { status: string }>(items: T[]) =>
  items.filter((x) => x.status === "CONFIRMED");
export const countEvent = (s: State, id: string) =>
  confirmed(s.registrations).filter((x) => x.eventId === id).length;
export const countSession = (s: State, id: string) =>
  confirmed(s.reservations).filter((x) => x.sessionId === id).length;
export function requireNoSessionOverlap(
  s: State,
  attendeeId: string,
  session: Session,
) {
  const { startsAt, endsAt } = session;
  if (!startsAt || !endsAt) return;
  const parents = new Set(
    confirmed(s.registrations)
      .filter((r) => r.attendeeId === attendeeId)
      .map((r) => r.id),
  );
  ensure(
    !confirmed(s.reservations).some((r) => {
      if (!parents.has(r.registrationId)) return false;
      const other = s.sessions.find((candidate) => candidate.id === r.sessionId);
      return (
        other?.status === "SCHEDULED" &&
        other.startsAt &&
        other.endsAt &&
        overlap(startsAt, endsAt, other.startsAt, other.endsAt)
      );
    }),
    "PERSONAL_SCHEDULE_CONFLICT",
    "This overlaps another reserved session in your schedule.",
  );
}
export const publicUser = ({
  id,
  email,
  displayName,
  role,
  active,
}: User): User => ({ id, email, displayName, role, active });
export function requireRole(
  user: User | null,
  ...roles: User["role"][]
): asserts user is User {
  ensure(
    user?.active,
    "UNAUTHENTICATED",
    "Your session has expired. Sign in again.",
    401,
  );
  ensure(
    roles.includes(user.role),
    "FORBIDDEN",
    "Your current role cannot perform this action.",
    403,
  );
}
export function owner(s: State, user: User | null, id: string): Event {
  requireRole(user, "ORGANIZER");
  const e = find(s.events, id);
  ensure(
    e.organizerId === user.id,
    "NOT_FOUND",
    "This event is unavailable.",
    404,
  );
  return e;
}
export function operator(
  s: State,
  user: User | null,
  id: string,
  staffOnly = false,
): Event {
  requireRole(user, "STAFF", "ORGANIZER");
  const e = find(s.events, id);
  ensure(
    (!staffOnly && user.role === "ORGANIZER" && e.organizerId === user.id) ||
      (user.role === "STAFF" &&
        s.assignments.some((a) => a.eventId === id && a.userId === user.id)),
    "FORBIDDEN",
    "You are not currently assigned to this event.",
    403,
  );
  return e;
}
export function editable(e: Event, now: string) {
  ensure(
    !terminal(e) && now < e.endsAt,
    "INVALID_STATE",
    "This event is closed for editing.",
  );
}
export function futureSession(session: Session, now: string) {
  ensure(
    session.status !== "CANCELLED" &&
      (!session.startsAt || now < session.startsAt),
    "INVALID_STATE",
    "Only draft or future scheduled sessions can be changed.",
  );
}
export function validEvent(data: EventInput) {
  ensure(data.title.trim(), "INVALID_INPUT", "Enter an event title.", 422);
  ensure(
    eventTypes.includes(data.type),
    "INVALID_INPUT",
    "Select an event type.",
    422,
  );
  try {
    new Intl.DateTimeFormat("en", { timeZone: data.timezone });
  } catch {
    fail("INVALID_INPUT", "Enter a valid IANA timezone.", 422);
  }
  positive(data.capacity);
  [
    data.startsAt,
    data.endsAt,
    data.registrationOpensAt,
    data.registrationClosesAt,
    data.cancellationDeadline,
  ].forEach(validInstant);
  ensure(
    data.startsAt < data.endsAt,
    "INVALID_INPUT",
    "Event end must follow its start.",
    422,
  );
  ensure(
    data.registrationOpensAt < data.registrationClosesAt &&
      data.registrationClosesAt <= data.startsAt,
    "INVALID_INPUT",
    "Registration must open before it closes, and close by event start.",
    422,
  );
  ensure(
    data.registrationOpensAt <= data.cancellationDeadline &&
      data.cancellationDeadline <= data.startsAt,
    "INVALID_INPUT",
    "Cancellation deadline must be between registration opening and event start.",
    422,
  );
}
export function validInstant(value: string) {
  ensure(
    !isNaN(Date.parse(value)) && value === new Date(value).toISOString(),
    "INVALID_INPUT",
    "Use a valid UTC date and time.",
    422,
  );
}
export function positive(n: number) {
  ensure(
    Number.isSafeInteger(n) && n > 0,
    "INVALID_INPUT",
    "Capacity must be a positive whole number.",
    422,
  );
}
export function allocations(s: State, now?: string) {
  return s.sessions.filter(
    (x) =>
      x.status === "SCHEDULED" &&
      s.events.find((e) => e.id === x.eventId)?.status !== "CANCELLED" &&
      (!now || (x.endsAt && x.endsAt > now)),
  );
}
export function validateSchedule(s: State, e: Event, session: Session) {
  ensure(
    session.roomId && session.startsAt && session.endsAt,
    "INVALID_INPUT",
    "Choose a room and complete the schedule.",
    422,
  );
  validInstant(session.startsAt);
  validInstant(session.endsAt);
  ensure(
    e.startsAt <= session.startsAt &&
      session.startsAt < session.endsAt &&
      session.endsAt <= e.endsAt,
    "INVALID_INPUT",
    "Session times must fit inside the event and end after the start.",
    422,
  );
  const room = find(s.rooms, session.roomId);
  ensure(
    room.active && find(s.venues, room.venueId).active,
    "NOT_ELIGIBLE",
    "Choose an active room in an active venue.",
  );
  ensure(
    session.capacity <= room.capacity,
    "INVALID_INPUT",
    `Session capacity exceeds ${room.name}’s ${room.capacity} places.`,
    422,
  );
  if (session.mode === "RESERVATION_REQUIRED") {
    ensure(
      session.reservationOpensAt && session.reservationClosesAt,
      "INVALID_INPUT",
      "Enter both reservation window times.",
      422,
    );
    validInstant(session.reservationOpensAt);
    validInstant(session.reservationClosesAt);
    ensure(
      session.reservationOpensAt < session.reservationClosesAt &&
        session.reservationClosesAt <= session.startsAt,
      "INVALID_INPUT",
      "Reservations must open before closing and close by session start.",
      422,
    );
  } else
    ensure(
      !session.reservationOpensAt && !session.reservationClosesAt,
      "INVALID_INPUT",
      "Open sessions do not have reservation windows.",
      422,
    );
  const conflicts = allocations(s).filter(
    (x) =>
      x.id !== session.id &&
      x.startsAt &&
      x.endsAt &&
      overlap(session.startsAt!, session.endsAt!, x.startsAt, x.endsAt),
  );
  ensure(
    !conflicts.some((x) => x.roomId === room.id),
    "ROOM_CONFLICT",
    `${room.name} is occupied during that interval. Choose another room or time.`,
  );
  for (const id of session.speakerIds) {
    const speaker = find(s.speakers, id);
    ensure(speaker.active, "NOT_ELIGIBLE", `${speaker.name} is inactive.`);
    ensure(
      !conflicts.some((x) => x.speakerIds.includes(id)),
      "SPEAKER_CONFLICT",
      `${speaker.name} has another session during that interval.`,
    );
  }
}
export function checkWindow(
  now: string,
  open: string,
  close: string,
  code: string,
  message: string,
) {
  ensure(open <= now && now < close, code, message);
}
export function notifyEvent(
  s: State,
  event: Event,
  type: "EVENT_STARTED" | "EVENT_CANCELLED",
) {
  if (!event.publishedAt) return;
  const recipients = new Set([
    ...confirmed(s.registrations)
      .filter((row) => row.eventId === event.id)
      .map((row) => row.attendeeId),
    ...(s.subscriptions ?? [])
      .filter((row) => row.eventId === event.id)
      .map((row) => row.userId),
  ]);
  for (const userId of recipients)
    s.notices.push({
      id: nextId(s),
      userId,
      eventId: event.id,
      sessionId: null,
      type,
      title: event.title,
      message:
        type === "EVENT_STARTED"
          ? "The event has started."
          : "The event has been cancelled.",
      createdAt: s.meta.now,
      readAt: null,
    });
}
export function nextId(s: State) {
  return `00000000-0000-4000-8000-${String(++s.sequence).padStart(12, "0")}`;
}
export function cancelChildren(s: State, registrationId: string) {
  confirmed(s.reservations)
    .filter((x) => x.registrationId === registrationId)
    .forEach((x) => {
      x.status = "CANCELLED";
      x.cancelledAt = s.meta.now;
    });
}
export function cancelSession(s: State, session: Session) {
  session.status = "CANCELLED";
  confirmed(s.reservations)
    .filter((x) => x.sessionId === session.id)
    .forEach((x) => {
      x.status = "CANCELLED";
      x.cancelledAt = s.meta.now;
    });
}
