import type { Reads, ReadParams } from "../contracts/api";
import type { State } from "./seed";
import type {
  User,
  Event,
  Counts,
  EventData,
  Report,
} from "../contracts/types";
import {
  ensure,
  requireRole,
  owner,
  operator,
  find,
  publicEvent,
  publicUser,
  countEvent,
  countSession,
} from "./rules";
function agenda(s: State, e: Event, privateView: boolean): EventData {
  const sessions = s.sessions.filter(
    (x) => x.eventId === e.id && (privateView || x.status === "SCHEDULED"),
  );
  return {
    event: e,
    sessions,
    rooms: s.rooms.filter((r) => sessions.some((x) => x.roomId === r.id)),
    venues: s.venues.filter((v) =>
      s.rooms.some(
        (r) => r.venueId === v.id && sessions.some((x) => x.roomId === r.id),
      ),
    ),
    speakers: s.speakers
      .filter((p) => sessions.some((x) => x.speakerIds.includes(p.id)))
      .map((p) => ({ ...p, contactEmail: "" })),
    counts: Object.fromEntries(
      sessions.map((x) => [x.id, countSession(s, x.id)]),
    ),
  };
}
function summary(s: State, e: Event) {
  return {
    event: e,
    confirmed: countEvent(s, e.id),
    venues: [...new Set(agenda(s, e, false).venues.map((x) => x.name))],
  };
}
function counts(rows: { status: string; attendance: unknown }[]): Counts {
  const confirmed = rows.filter((r) => r.status === "CONFIRMED").length;
  const checkedIn = rows.filter((r) => r.attendance).length;
  return {
    confirmed,
    checkedIn,
    cancelled: rows.filter((r) => r.status === "CANCELLED").length,
    rate: confirmed ? checkedIn / confirmed : null,
  };
}
export function query<K extends keyof Reads>(
  s: State,
  user: User | null,
  key: K,
  p: ReadParams = {},
): Reads[K] {
  let result: Reads[keyof Reads];
  switch (key) {
    case "meta":
      result = s.meta;
      break;
    case "me":
      result = user ? publicUser(user) : null;
      break;
    case "user":
      result = query(s, user, "users").find((u) => u.id === p.id) ?? null;
      break;
    case "resource":
      result =
        query(s, user, "resources")[p.kind!].find((x) => x.id === p.id) ?? null;
      break;
    case "venueOptions":
      result = query(s, user, "resources").venues;
      break;
    case "usersPage":
    case "eventsPage":
    case "noticesPage":
    case "resourcePage": {
      const match = (v: string) =>
        v.toLowerCase().includes((p.q ?? "").toLowerCase());
      const rows =
        key === "usersPage"
          ? query(s, user, "users").filter(
              (u) =>
                match(u.displayName + u.email) &&
                (!p.role || u.role === p.role) &&
                (!p.active || String(u.active) === p.active),
            )
          : key === "resourcePage"
            ? query(s, user, "resources")[p.kind!].filter(
                (r) =>
                  match(r.name) && (!p.active || String(r.active) === p.active),
              )
            : key === "noticesPage"
              ? query(s, user, "notices").filter((n) => !p.unread || !n.readAt)
              : query(
                  s,
                  user,
                  p.audience === "owner"
                    ? "owned"
                    : p.audience === "staff"
                      ? "assigned"
                      : "events",
                ).filter(
                  (x) =>
                    match(x.event.title) &&
                    (!p.type || p.type === x.event.type) &&
                    (!p.status || p.status === x.event.status),
                );
      const start = (p.page ?? 0) * (p.pageSize ?? 10);
      result = {
        items: rows.slice(start, start + (p.pageSize ?? 10)),
        total: rows.length,
      } as Reads[typeof key];
      break;
    }
    case "users":
      requireRole(user, "ADMIN");
      result = s.users.map(publicUser);
      break;
    case "resources":
      requireRole(user, "ORGANIZER");
      result = { venues: s.venues, rooms: s.rooms, speakers: s.speakers };
      break;
    case "events":
      result = s.events
        .filter(publicEvent)
        .sort(
          (a, b) =>
            a.startsAt.localeCompare(b.startsAt) || a.id.localeCompare(b.id),
        )
        .map((e) => summary(s, e));
      break;
    case "owned":
      requireRole(user, "ORGANIZER");
      result = s.events
        .filter((e) => e.organizerId === user.id)
        .map((e) => summary(s, e));
      break;
    case "assigned":
      requireRole(user, "STAFF");
      result = s.events
        .filter((e) =>
          s.assignments.some((a) => a.eventId === e.id && a.userId === user.id),
        )
        .map((e) => summary(s, e));
      break;
    case "operationEvent": {
      const e = operator(s, user, p.id!, true);
      result = agenda(s, e, false);
      break;
    }
    case "event": {
      const e = find(s.events, p.id);
      ensure(publicEvent(e), "NOT_FOUND", "This event is unavailable.", 404);
      result = agenda(s, e, false);
      break;
    }
    case "workspace": {
      const e = owner(s, user, p.id!);
      result = {
        ...agenda(s, e, true),
        rooms: s.rooms,
        venues: s.venues,
        speakers: s.speakers,
        confirmed: countEvent(s, e.id),
        staff: s.users
          .filter((u) =>
            s.assignments.some((a) => a.eventId === e.id && a.userId === u.id),
          )
          .map(publicUser),
        eligibleStaff: s.users
          .filter((u) => u.active && u.role === "STAFF")
          .map(publicUser),
      };
      break;
    }
    case "my": {
      requireRole(user, "ATTENDEE");
      const registrations = s.registrations
        .filter((r) => r.attendeeId === user.id)
        .map((r) => ({ ...r, code: r.status === "CONFIRMED" ? r.code : "" }));
      const reservations = s.reservations.filter((r) =>
        registrations.some((p) => p.id === r.registrationId),
      );
      const bookmarks = s.bookmarks.filter((b) =>
        registrations.some(
          (r) => r.id === b.registrationId && r.status === "CONFIRMED",
        ),
      );
      const events = s.events.filter((e) =>
        registrations.some((r) => r.eventId === e.id),
      );
      const sessions = s.sessions.filter(
        (x) => events.some((e) => e.id === x.eventId) && x.publicAt,
      );
      const rooms = s.rooms.filter((r) =>
        sessions.some((x) => x.roomId === r.id),
      );
      result = {
        registrations,
        reservations,
        bookmarks,
        events,
        sessions,
        rooms,
        venues: s.venues.filter((v) => rooms.some((r) => r.venueId === v.id)),
        speakers: s.speakers
          .filter((p) => sessions.some((x) => x.speakerIds.includes(p.id)))
          .map((x) => ({ ...x, contactEmail: "" })),
      };
      break;
    }
    case "participantPage": {
      const data = query(s, user, "participants", p);
      const rows = data.registrations
        .flatMap((r) =>
          (p.sessionId
            ? data.reservations.filter(
                (b) => b.sessionId === p.sessionId && b.registrationId === r.id,
              )
            : [null]
          ).map((b) => ({
            ...r,
            recordStatus: b?.status ?? r.status,
            checkedIn: b ? b.attendance : r.attendance,
          })),
        )
        .filter(
          (r) =>
            (!p.status || r.recordStatus === p.status) &&
            (!p.attended || Boolean(r.checkedIn) === (p.attended === "true")) &&
            [r.displayName, r.email, r.code]
              .join(" ")
              .toLowerCase()
              .includes((p.q ?? "").toLowerCase()),
        );
      const start = (p.page ?? 0) * (p.pageSize ?? 10);
      result = {
        items: rows.slice(start, start + (p.pageSize ?? 10)),
        total: rows.length,
      };
      break;
    }
    case "participants": {
      operator(s, user, p.id!);
      result = {
        registrations: s.registrations
          .filter((r) => r.eventId === p.id)
          .map((r) => ({
            ...r,
            ...{
              displayName: find(s.users, r.attendeeId).displayName,
              email: find(s.users, r.attendeeId).email,
            },
          })),
        reservations: s.reservations.filter((r) => r.eventId === p.id),
        sessions: s.sessions.filter(
          (x) => x.eventId === p.id && x.status !== "DRAFT",
        ),
      };
      break;
    }
    case "report": {
      owner(s, user, p.id!);
      const report: Report = {
        eventId: p.id!,
        ...counts(s.registrations.filter((r) => r.eventId === p.id)),
        sessions: s.sessions
          .filter((x) => x.eventId === p.id && x.status !== "DRAFT")
          .map((session) => ({
            session,
            capacity: session.capacity,
            ...(session.mode === "OPEN"
              ? { mode: "OPEN" as const, counts: null }
              : {
                  mode: "RESERVATION_REQUIRED" as const,
                  counts: counts(
                    s.reservations.filter((r) => r.sessionId === session.id),
                  ),
                }),
          })),
      };
      result = report;
      break;
    }
    case "notices":
      requireRole(user, "ATTENDEE");
      result = s.notices
        .filter((n) => n.userId === user.id)
        .sort((a, b) => b.id.localeCompare(a.id));
      break;
    default:
      throw new Error("Unknown read operation");
  }
  return structuredClone(result) as Reads[K];
}
