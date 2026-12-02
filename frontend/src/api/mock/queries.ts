import type { Reads, ReadParams } from "../contracts/api";
import type { State } from "./seed";
import { activeWaitlist } from "./waitlist";
import { day, dayBounds } from "../../shared/time";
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
    confirmed: countEvent(s, e.id),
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
    case "eventsPage": {
      const now = s.meta.now;
      const scope =
        p.audience === "owner"
          ? "owned"
          : p.audience === "staff"
            ? "assigned"
            : "events";
      const follows = (id: string) =>
        !!s.subscriptions?.some(
          (x) => x.userId === user?.id && x.eventId === id,
        );
      const candidates =
        p.audience === "subscribed"
          ? s.events
              .filter((e) => follows(e.id))
              .map((e) => ({
                event: e,
                venues: agenda(s, e, false).venues.map((v) => v.name),
                confirmed: countEvent(s, e.id),
              }))
          : query(s, user, scope);
      const rows = candidates
        .map((row) => ({
          ...row,
          event: { ...row.event, subscribed: follows(row.event.id) },
        }))
        .filter(({ event: e, venues, confirmed }) => {
          const registration =
            e.status === "PUBLISHED" &&
            e.registrationOpensAt <= now &&
            now < e.registrationClosesAt
              ? "open"
              : "closed";
          const phase =
            e.startsAt > now ? "upcoming" : e.endsAt > now ? "ongoing" : "past";
          return (
            (!p.type || p.type === e.type) &&
            (!p.status || p.status === e.status) &&
            (!p.q ||
              (e.title + " " + e.description)
                .toLowerCase()
                .includes(p.q.toLowerCase())) &&
            (!p.venue ||
              venues.some((v) =>
                v.toLowerCase().includes(p.venue!.toLowerCase()),
              )) &&
            (!p.phase || p.phase === phase) &&
            (!p.registration || p.registration === registration) &&
            (!p.space ||
              p.space === (e.capacity <= confirmed ? "full" : "available")) &&
            (!p.from ||
              Date.parse(e.endsAt) > dayBounds(p.from, e.timezone)[0]) &&
            (!p.to || day(e.startsAt, e.timezone) <= p.to)
          );
        });
      const start = (p.page ?? 0) * (p.pageSize ?? 10);
      rows.sort((a, b) => {
        if (p.sort === "title")
          return a.event.title.localeCompare(b.event.title);
        if (p.sort === "-startsAt")
          return b.event.startsAt.localeCompare(a.event.startsAt);
        if (p.sort === "-publishedAt")
          return (b.event.publishedAt ?? "").localeCompare(
            a.event.publishedAt ?? "",
          );
        if (p.sort === "-seatsLeft")
          return (
            b.event.capacity - b.confirmed - (a.event.capacity - a.confirmed)
          );
        return a.event.startsAt.localeCompare(b.event.startsAt);
      });
      result = {
        items: rows.slice(start, start + (p.pageSize ?? 10)),
        total: rows.length,
      };
      break;
    }
    case "organizerCalendar": {
      requireRole(user, "ORGANIZER");
      const overlaps = (start: string, end: string) =>
        start < p.to! && end > p.from!;
      const entries = query(s, user, "owned").flatMap(({ event, venues }) => {
        if (!overlaps(event.startsAt, event.endsAt)) return [];
        const shared = {
          eventId: event.id,
          eventTitle: event.title,
          timezone: event.timezone,
        };
        return [
          {
            ...shared,
            sessionId: null as string | null,
            title: event.title,
            status: event.status,
            startsAt: event.startsAt,
            endsAt: event.endsAt,
            venue: venues.join(" · ") || null,
            room: null as string | null,
          },
          ...s.sessions
            .filter(
              (item) =>
                item.eventId === event.id &&
                item.startsAt &&
                item.endsAt &&
                overlaps(item.startsAt, item.endsAt),
            )
            .map((item) => {
              const room = s.rooms.find((r) => r.id === item.roomId);
              return {
                ...shared,
                sessionId: item.id,
                title: item.title,
                status: item.status,
                startsAt: item.startsAt!,
                endsAt: item.endsAt!,
                room: room?.name ?? null,
                venue:
                  s.venues.find((v) => v.id === room?.venueId)?.name ?? null,
              };
            }),
        ];
      });
      result = { entries };
      break;
    }
    case "waitlistCounts": {
      owner(s, user, p.id!);
      const counts = new Map<string | null, number>();
      for (const e of activeWaitlist(s).filter((w) => w.eventId === p.id)) {
        const key = e.sessionId ?? null;
        counts.set(key, (counts.get(key) ?? 0) + 1);
      }
      result = {
        entries: [...counts].map(([sessionId, count]) => ({
          sessionId,
          count,
        })),
      };
      break;
    }
    case "usersPage":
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
          : query(s, user, "resources")[p.kind!].filter(
              (r) =>
                match(r.name) && (!p.active || String(r.active) === p.active),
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
      const subscribed = !!s.subscriptions?.some(
        (x) => x.userId === user?.id && x.eventId === e.id,
      );
      ensure(
        publicEvent(e) ||
          (e.status === "CANCELLED" &&
            (subscribed ||
              s.registrations.some(
                (x) => x.eventId === e.id && x.attendeeId === user?.id,
              ))),
        "NOT_FOUND",
        "This event is unavailable.",
        404,
      );
      result = { ...agenda(s, e, false), event: { ...e, subscribed } };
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
    case "unreadNotices":
    case "inbox": {
      const own = s.notices
        .filter((n) => n.userId === user?.id && n.type)
        .sort(
          (a, b) =>
            b.createdAt.localeCompare(a.createdAt) || b.id.localeCompare(a.id),
        );
      const unreadCount = own.filter((n) => !n.readAt).length;
      if (key === "unreadNotices") {
        result = { unreadCount };
        break;
      }
      const start = p.cursor ? own.findIndex((n) => n.id === p.cursor) + 1 : 0;
      const items = own
        .slice(start)
        .filter((n) => !p.unread || !n.readAt)
        .slice(0, 21);
      const hasMore = items.length > 20;
      const page = items
        .slice(0, 20)
        .map((n) => ({
          id: n.id,
          eventId: n.eventId,
          type: n.type!,
          title: n.title,
          message: n.message,
          createdAt: n.createdAt,
          readAt: n.readAt,
        }));
      result = {
        items: page,
        unreadCount,
        hasMore,
        nextCursor: hasMore ? page[19]!.id : null,
      };
      break;
    }
    case "registrationGroupsPage": {
      const data = query(s, user, "my");
      const current = (r: (typeof data.registrations)[number]) =>
        r.status === "CONFIRMED" &&
        data.events.some(
          (e) =>
            e.id === r.eventId &&
            ["PUBLISHED", "ONGOING"].includes(e.status) &&
            e.endsAt > s.meta.now,
        );
      const groups = data.events
        .flatMap((e) => {
          const registrations = data.registrations
            .filter((r) => r.eventId === e.id && current(r) !== !!p.history)
            .map((r) => ({ ...r, attended: !!r.attendance }));
          const reservations = data.reservations
            .filter((r) => r.eventId === e.id)
            .flatMap((r) => {
              const parent = data.registrations.find(
                (x) => x.id === r.registrationId,
              );
              const session = data.sessions.find((x) => x.id === r.sessionId);
              if (!parent || !session) return [];
              const active =
                current(parent) &&
                r.status === "CONFIRMED" &&
                session.status === "SCHEDULED" &&
                (session.endsAt ?? "") > s.meta.now;
              return active === !!p.history
                ? []
                : [
                    {
                      ...r,
                      title: session.title,
                      room:
                        data.rooms.find((x) => x.id === session.roomId)?.name ??
                        null,
                      startsAt: session.startsAt,
                      endsAt: session.endsAt,
                      attended: !!r.attendance,
                    },
                  ];
            });
          return registrations.length || reservations.length
            ? [
                {
                  ...e,
                  coverKey: e.coverKey ?? null,
                  venues: agenda(s, e, false).venues.map((v) => v.name),
                  registrations,
                  reservations,
                },
              ]
            : [];
        })
        .sort((a, b) =>
          p.history
            ? b.startsAt.localeCompare(a.startsAt)
            : a.startsAt.localeCompare(b.startsAt),
        );
      const size = p.pageSize ?? 10;
      const start = (p.page ?? 0) * size;
      result = {
        items: groups.slice(start, start + size),
        total: groups.length,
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
        waitlist: activeWaitlist(s)
          .filter((w) => w.attendeeId === user.id)
          .map((w) => ({
            eventId: w.eventId,
            sessionId: w.sessionId ?? null,
            joinedAt: w.joinedAt,
            eventTitle: find(s.events, w.eventId).title,
            sessionTitle: w.sessionId
              ? find(s.sessions, w.sessionId).title
              : null,
          })),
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
    default:
      throw new Error("Unknown read operation");
  }
  return structuredClone(result) as Reads[K];
}
