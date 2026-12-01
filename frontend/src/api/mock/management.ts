import {
  roles,
  type User,
  type UserInput,
  type Resources,
  type EventInput,
  type SessionInput,
  type ScheduleInput,
} from "../contracts/types";
import type { State } from "./seed";
import {
  allocations,
  ensure,
  find,
  requireRole,
  nextId,
  owner,
  positive,
  publicEvent,
  validEvent,
  validateSchedule,
  editable,
  futureSession,
  confirmed,
  countEvent,
  countSession,
  notifyEvent,
  cancelSession,
  cancelChildren,
  terminal,
} from "./rules";
export function saveUser(
  s: State,
  actor: User | null,
  id: string | undefined,
  data: UserInput,
) {
  requireRole(actor, "ADMIN");
  ensure(
    data.displayName.trim() &&
      /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(data.email.trim()),
    "INVALID_INPUT",
    "Enter a name and valid email address.",
    422,
  );
  ensure(
    roles.includes(data.role),
    "INVALID_INPUT",
    "Choose an existing role.",
    422,
  );
  const email = data.email.trim().toLowerCase();
  ensure(
    !s.users.some((u) => u.id !== id && u.email === email),
    "DUPLICATE_EMAIL",
    "This email already belongs to an account.",
  );
  if (id) {
    const user = find(s.users, id);
    if (user.role !== data.role || !data.active) {
      ensure(
        !(
          user.role === "ADMIN" &&
          user.active &&
          (data.role !== "ADMIN" || !data.active) &&
          s.users.filter((u) => u.active && u.role === "ADMIN").length === 1
        ),
        "LAST_ADMIN",
        "Keep at least one active administrator.",
      );
      const owned = s.events.some((e) => e.organizerId === id && !terminal(e));
      const assigned = s.assignments.some(
        (a) => a.userId === id && !terminal(find(s.events, a.eventId)),
      );
      const registered = confirmed(s.registrations).some(
        (r) =>
          r.attendeeId === id &&
          ["PUBLISHED", "ONGOING"].includes(find(s.events, r.eventId).status),
      );
      ensure(
        !owned && !assigned && !registered,
        "ACTIVE_REFERENCES",
        "Resolve active event ownership, staff assignments or confirmed participation before changing this account’s role or access.",
      );
    }
    Object.assign(user, {
      ...data,
      email,
      password: data.password || user.password,
    });
    return { id };
  }
  ensure(
    data.password && data.password.length >= 8,
    "INVALID_INPUT",
    "Use an initial password of at least 8 characters.",
    422,
  );
  const created = { ...data, email, id: nextId(s), password: data.password };
  s.users.push(created);
  return { id: created.id };
}
export function saveResource<K extends keyof Resources>(
  s: State,
  actor: User | null,
  kind: K,
  id: string | undefined,
  data: Omit<Resources[K][number], "id">,
) {
  requireRole(actor, "ORGANIZER");
  ensure(data.name.trim(), "INVALID_INPUT", "Enter a name.", 422);
  const item = { ...data, id: id ?? nextId(s) } as Resources[K][number];
  if (kind === "venues") {
    const venue = item as Resources["venues"][number];
    ensure(
      venue.active || !s.rooms.some((r) => r.venueId === id && r.active),
      "ACTIVE_REFERENCES",
      "Deactivate the venue’s active rooms first.",
    );
  }
  if (kind === "rooms") {
    const room = item as Resources["rooms"][number];
    positive(room.capacity);
    const venue = find(s.venues, room.venueId);
    ensure(
      !room.active || venue.active,
      "NOT_ELIGIBLE",
      "A room needs an active venue before activation.",
    );
    if (id)
      ensure(
        find(s.rooms, id).venueId === room.venueId,
        "INVALID_INPUT",
        "An existing room’s venue is fixed.",
        422,
      );
    ensure(
      !s.rooms.some(
        (r) =>
          r.id !== id &&
          r.venueId === room.venueId &&
          r.name.trim().toLowerCase() === room.name.trim().toLowerCase(),
      ),
      "DUPLICATE_ROOM",
      "That room name already exists in this venue.",
    );
    ensure(
      !allocations(s, s.meta.now).some(
        (x) => x.roomId === id && (!room.active || x.capacity > room.capacity),
      ),
      "ACTIVE_REFERENCES",
      "This change would invalidate a running or future scheduled session.",
    );
  }
  if (kind === "speakers") {
    const speaker = item as Resources["speakers"][number];
    ensure(
      !speaker.contactEmail ||
        /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(speaker.contactEmail),
      "INVALID_INPUT",
      "Enter a valid contact email.",
      422,
    );
    ensure(
      speaker.active ||
        !allocations(s, s.meta.now).some((x) => x.speakerIds.includes(item.id)),
      "ACTIVE_REFERENCES",
      "This speaker has a running or future assignment.",
    );
  }
  if (id) Object.assign(find<{ id: string }>(s[kind], id), item);
  else (s[kind] as Resources[K][number][]).push(item);
  return { id: item.id };
}
export function saveEvent(
  s: State,
  user: User | null,
  id: string | undefined,
  data: EventInput,
) {
  requireRole(user, "ORGANIZER");
  validEvent(data);
  if (!id) {
    const e = {
      ...data,
      id: nextId(s),
      organizerId: user.id,
      status: "DRAFT" as const,
      publishedAt: null,
    };
    s.events.push(e);
    return { id: e.id };
  }
  const e = owner(s, user, id);
  editable(e, s.meta.now);
  if (e.publishedAt)
    ensure(
      e.startsAt === data.startsAt &&
        e.endsAt === data.endsAt &&
        e.timezone === data.timezone,
      "INVALID_STATE",
      "Event dates and timezone are fixed after publication.",
    );
  ensure(
    data.capacity >= countEvent(s, id),
    "INVALID_INPUT",
    "Capacity cannot fall below confirmed registrations.",
    422,
  );
  for (const session of s.sessions.filter(
    (x) => x.eventId === id && x.status === "SCHEDULED",
  ))
    validateSchedule(s, { ...e, ...data }, session);
  Object.assign(e, data);
  return { id };
}
export function lifecycle(
  s: State,
  user: User | null,
  id: string,
  action: "publish" | "start" | "complete" | "cancel",
) {
  const e = owner(s, user, id),
    now = s.meta.now;
  if (action === "publish") {
    ensure(
      e.status === "DRAFT" && now < e.startsAt,
      "INVALID_STATE",
      "Publish a draft before the event starts.",
    );
    validEvent(e);
    const sessions = s.sessions.filter(
      (x) => x.eventId === id && x.status !== "CANCELLED",
    );
    ensure(
      sessions.length && sessions.every((x) => x.status === "SCHEDULED"),
      "INVALID_STATE",
      "Schedule every active session before publishing.",
    );
    sessions.forEach((x) => validateSchedule(s, e, x));
    e.status = "PUBLISHED";
    e.publishedAt = now;
    sessions.forEach((x) => {
      x.publicAt = now;
    });
  } else if (action === "start") {
    ensure(
      e.status === "PUBLISHED" && e.startsAt <= now && now < e.endsAt,
      "INVALID_STATE",
      "Start a published event during its event interval.",
    );
    e.status = "ONGOING";
  } else if (action === "complete") {
    ensure(
      ["PUBLISHED", "ONGOING"].includes(e.status) && now >= e.endsAt,
      "INVALID_STATE",
      "Complete an ongoing or missed-start published event at or after its end.",
    );
    e.status = "COMPLETED";
  } else {
    ensure(
      e.status === "DRAFT" || (e.status === "PUBLISHED" && now < e.startsAt),
      "INVALID_STATE",
      "Cancel a draft or a published event before it starts.",
    );
    notifyEvent(
      s,
      e,
      "Event cancelled",
      `${e.title} has been cancelled. Your registration and active reservations are cancelled.`,
    );
    e.status = "CANCELLED";
    s.sessions
      .filter((x) => x.eventId === id && x.status !== "CANCELLED")
      .forEach((x) => cancelSession(s, x));
    confirmed(s.registrations)
      .filter((x) => x.eventId === id)
      .forEach((x) => {
        x.status = "CANCELLED";
        x.cancelledAt = now;
        cancelChildren(s, x.id);
      });
  }
  return { id };
}
export function saveSession(
  s: State,
  user: User | null,
  eventId: string,
  id: string | undefined,
  data: SessionInput,
) {
  const e = owner(s, user, eventId);
  editable(e, s.meta.now);
  positive(data.capacity);
  ensure(
    data.title.trim() && ["OPEN", "RESERVATION_REQUIRED"].includes(data.mode),
    "INVALID_INPUT",
    "Enter a title and admission mode.",
    422,
  );
  if (!id) {
    const session = {
      ...data,
      id: nextId(s),
      eventId,
      status: "DRAFT" as const,
      publicAt: null,
      roomId: null,
      startsAt: null,
      endsAt: null,
      reservationOpensAt: null,
      reservationClosesAt: null,
      speakerIds: [],
    };
    s.sessions.push(session);
    return { id: session.id };
  }
  const session = find(s.sessions, id);
  ensure(session.eventId === eventId, "NOT_FOUND", "Session unavailable.", 404);
  futureSession(session, s.meta.now);
  ensure(
    !session.publicAt || session.mode === data.mode,
    "INVALID_STATE",
    "Admission mode is fixed once a session becomes public.",
  );
  ensure(
    data.capacity >= countSession(s, id),
    "INVALID_INPUT",
    "Capacity cannot fall below confirmed reservations.",
    422,
  );
  const proposal = { ...session, ...data };
  if (session.mode !== data.mode && data.mode === "OPEN") {
    proposal.reservationOpensAt = null;
    proposal.reservationClosesAt = null;
  }
  if (
    session.mode !== data.mode &&
    data.mode === "RESERVATION_REQUIRED" &&
    session.startsAt
  ) {
    proposal.reservationOpensAt = e.registrationOpensAt;
    proposal.reservationClosesAt = session.startsAt;
  }
  if (session.status === "SCHEDULED") validateSchedule(s, e, proposal);
  Object.assign(session, proposal);
  return { id };
}
export function schedule(
  s: State,
  user: User | null,
  eventId: string,
  id: string,
  data: ScheduleInput,
) {
  const e = owner(s, user, eventId),
    session = find(s.sessions, id);
  ensure(session.eventId === eventId, "NOT_FOUND", "Session unavailable.", 404);
  editable(e, s.meta.now);
  futureSession(session, s.meta.now);
  if (publicEvent(e))
    ensure(
      s.meta.now < data.startsAt,
      "INVALID_STATE",
      "Schedule a future session on a public event.",
    );
  const history = s.reservations.filter((x) => x.sessionId === id);
  ensure(
    !confirmed(history).length ||
      (session.startsAt === data.startsAt && session.endsAt === data.endsAt),
    "INVALID_STATE",
    "This session has bookings. Cancel it and create a replacement to change its time.",
  );
  ensure(
    !history.length ||
      (session.reservationOpensAt === data.reservationOpensAt &&
        session.reservationClosesAt === data.reservationClosesAt),
    "INVALID_STATE",
    "The reservation window is fixed once reservation history exists.",
  );
  const proposal = { ...session, ...data, status: "SCHEDULED" as const };
  validateSchedule(s, e, proposal);
  const changed =
    session.startsAt !== data.startsAt ||
    session.endsAt !== data.endsAt ||
    session.roomId !== data.roomId;
  Object.assign(session, proposal);
  if (e.publishedAt) {
    session.publicAt ??= s.meta.now;
    if (changed)
      notifyEvent(
        s,
        e,
        "Schedule updated",
        `${session.title} has a new time or room. Check the updated agenda.`,
        id,
      );
  }
  return { id };
}
export function speakers(
  s: State,
  user: User | null,
  eventId: string,
  id: string,
  speakerIds: string[],
) {
  const e = owner(s, user, eventId),
    session = find(s.sessions, id);
  ensure(session.eventId === eventId, "NOT_FOUND", "Session unavailable.", 404);
  editable(e, s.meta.now);
  futureSession(session, s.meta.now);
  const ids = [...new Set(speakerIds)];
  ids.forEach((x) =>
    ensure(
      find(s.speakers, x).active,
      "NOT_ELIGIBLE",
      "Only active speakers can be assigned.",
    ),
  );
  if (session.status === "SCHEDULED")
    validateSchedule(s, e, { ...session, speakerIds: ids });
  const changed =
    [...session.speakerIds].sort().join() !== [...ids].sort().join();
  session.speakerIds = ids;
  if (changed && session.publicAt)
    notifyEvent(
      s,
      e,
      "Speakers updated",
      `The speakers for ${session.title} have changed.`,
      id,
    );
  return { id };
}
export function assignStaff(
  s: State,
  user: User | null,
  eventId: string,
  staffIds: string[],
) {
  const e = owner(s, user, eventId);
  ensure(
    !terminal(e),
    "INVALID_STATE",
    "Staff assignments are closed on terminal events.",
  );
  staffIds.forEach((id) => {
    const u = find(s.users, id);
    ensure(
      u.active && u.role === "STAFF",
      "NOT_ELIGIBLE",
      "Choose active Event Staff accounts only.",
    );
  });
  s.assignments = s.assignments
    .filter((a) => a.eventId !== eventId)
    .concat([...new Set(staffIds)].map((userId) => ({ eventId, userId })));
  return { id: eventId };
}
