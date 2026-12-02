import { useEffect, useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { useApp, useAction, useRead } from "../../app/state";
import type {
  Event,
  EventSummary,
  MyData,
  User,
} from "../../api/contracts/types";
import {
  Empty,
  ErrorMessage,
  Field,
  PageTitle,
  QueryState,
  Save,
  Status,
  Pagination,
} from "../../shared/ui";
import {
  CalendarBoard,
  useCalendar,
  type CalendarItem,
} from "../calendar/Calendar";
import { EventCover } from "../events/EventCover";
import { WaitlistControl } from "../participation/Waitlist";
import {
  confirmedEvents,
  EventScheduleWarning,
  overlappingEvents,
} from "../participation/EventScheduleWarning";
import { date, time } from "../../shared/time";

export function ProfilePage() {
  const { user } = useApp();
  const meta = useRead("meta");
  if (!user) return null;
  return (
    <>
      <PageTitle title="My profile" />
      <ProfileForm key={user.id + user.email + user.displayName} user={user} />
      {user.role === "ORGANIZER" && (
        <section className="surface profile-section">
          <h2>Planning calendar</h2>
          <Link className="button secondary" to="/organizer/calendar">
            Open planning calendar
          </Link>
        </section>
      )}
      {meta.data && user.role === "ATTENDEE" && (
        <AttendeeProfile now={meta.data.now} />
      )}
      {meta.data && user.role === "STAFF" && (
        <StaffCalendar now={meta.data.now} />
      )}
    </>
  );
}
function ProfileForm({ user }: { user: User }) {
  const [name, setName] = useState(user.displayName),
    [email, setEmail] = useState(user.email),
    [password, setPassword] = useState("");
  const action = useAction("updateProfile", "");
  const navigate = useNavigate();
  const emailChanged = email.trim().toLowerCase() !== user.email;
  const { announce } = useApp();
  return (
    <form
      className="surface profile-form"
      onSubmit={async (e) => {
        e.preventDefault();
        const result = await action.run({
          displayName: name,
          email,
          ...(emailChanged ? { currentPassword: password } : {}),
        });
        if (result?.signInRequired) {
          announce("Email updated. Sign in with your new address.");
          navigate("/login", { replace: true });
        } else if (result) announce("Profile updated");
      }}
    >
      <div className="section-heading">
        <h2>Account details</h2>
        <Status value={user.role} />
      </div>
      <ErrorMessage error={action.error} />
      <div className="form-grid">
        <Field label="Display name">
          <input
            value={name}
            onChange={(e) => setName(e.target.value)}
            required
            maxLength={160}
            autoComplete="name"
          />
        </Field>
        <Field label="Email address">
          <input
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
            type="email"
            maxLength={254}
            autoComplete="email"
          />
        </Field>
      </div>
      {emailChanged && (
        <Field
          label="Current password"
          hint="Changing your email signs you out on all devices."
        >
          <input
            type="password"
            autoComplete="current-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
            maxLength={72}
          />
        </Field>
      )}
      <div className="form-actions">
        <Save pending={action.isPending} label="Save profile" />
      </div>
    </form>
  );
}
function StaffCalendar({ now }: { now: string }) {
  const q = useRead("assigned");
  return (
    <section className="profile-section">
      <h2>Assigned events calendar</h2>
      <QueryState pending={q.isPending} error={q.error} retry={q.refetch}>
        <PersonalCalendar
          now={now}
          items={(q.data ?? []).map((x: EventSummary) =>
            eventItem(
              x.event,
              x.venues.join(" · "),
              "/staff/events/" + x.event.id,
            ),
          )}
        />
      </QueryState>
    </section>
  );
}
function PersonalCalendar({
  now,
  items,
}: {
  now: string;
  items: CalendarItem[];
}) {
  const calendar = useCalendar(now);
  return <CalendarBoard calendar={calendar} items={items} />;
}
function eventItem(event: Event, location: string, href: string): CalendarItem {
  return {
    id: event.id,
    group: event.id,
    title: event.title,
    status: event.status,
    startsAt: event.startsAt,
    endsAt: event.endsAt,
    kind: "event",
    zone: event.timezone,
    location,
    href,
  };
}
function venueFor(data: MyData, eventId: string, sessionId?: string) {
  const roomIds = new Set(
    data.sessions
      .filter(
        (s) => s.eventId === eventId && (!sessionId || s.id === sessionId),
      )
      .map((s) => s.roomId),
  );
  const venues = new Set(
    data.rooms.filter((r) => roomIds.has(r.id)).map((r) => r.venueId),
  );
  return data.venues
    .filter((v) => venues.has(v.id))
    .map((v) => v.name)
    .join(" · ");
}
function AttendeeProfile({ now }: { now: string }) {
  const q = useRead("my");
  return (
    <QueryState pending={q.isPending} error={q.error} retry={q.refetch}>
      {q.data && <AttendeeDetails data={q.data} now={now} />}
    </QueryState>
  );
}
function AttendeeDetails({ data, now }: { data: MyData; now: string }) {
  const { hash } = useLocation();
  useEffect(() => {
    if (hash === "#waitlists")
      document.getElementById("waitlists")?.scrollIntoView();
  }, [hash]);
  const [filter, setFilter] = useState("all"),
    [page, setPage] = useState(0);
  const events = new Map(data.events.map((e) => [e.id, e]));
  const sessions = new Map(data.sessions.map((s) => [s.id, s]));
  const registrations = data.registrations.filter(
    (r) => r.status === "CONFIRMED",
  );
  const active = new Set(registrations.map((r) => r.id));
  const registeredEvents = confirmedEvents(data);
  const entries: CalendarItem[] = registrations.flatMap((r) => {
    const e = events.get(r.eventId);
    return e
      ? [eventItem(e, venueFor(data, e.id), "/me/registrations/" + r.id)]
      : [];
  });
  const reserved = new Set(
    data.reservations
      .filter((r) => r.status === "CONFIRMED" && active.has(r.registrationId))
      .map((r) => r.sessionId),
  );
  const saved = new Set(
    data.bookmarks
      .filter((b) => active.has(b.registrationId))
      .map((b) => b.sessionId),
  );
  for (const id of new Set([...reserved, ...saved])) {
    const s = sessions.get(id),
      e = s && events.get(s.eventId);
    if (!s?.startsAt || !s.endsAt || !e || s.status === "CANCELLED") continue;
    const kind = reserved.has(id) ? "reserved" : "bookmark";
    entries.push({
      id,
      group: e.id,
      title: s.title,
      status: kind === "reserved" ? "CONFIRMED" : "BOOKMARKED",
      startsAt: s.startsAt,
      endsAt: s.endsAt,
      kind,
      location: venueFor(data, e.id, id),
      zone: e.timezone,
      href: "/events/" + e.id + "#session-" + id,
    });
  }
  const records = [
    ...data.registrations.flatMap((r) => {
      const e = events.get(r.eventId);
      return e
        ? [
            {
              id: r.id,
              event: e,
              title: e.title,
              start: e.startsAt,
              end: e.endsAt,
              zone: e.timezone,
              status: r.status,
              location: venueFor(data, e.id),
              label: "Event registration",
              attendance: r.attendance?.checkedInAt,
              actions: [
                {
                  to: "/me/registrations/" + r.id,
                  label:
                    r.status === "CONFIRMED" ? "View pass" : "View details",
                },
                ...(e.status === "CANCELLED"
                  ? []
                  : [{ to: "/events/" + e.id, label: "View event" }]),
              ],
            },
          ]
        : [];
    }),
    ...data.reservations.flatMap((r) => {
      const e = events.get(r.eventId),
        s = sessions.get(r.sessionId);
      return e && s
        ? [
            {
              id: r.id,
              event: e,
              title: s.title,
              start: s.startsAt ?? e.startsAt,
              end: s.endsAt ?? e.endsAt,
              zone: e.timezone,
              status: r.status,
              location: venueFor(data, e.id, s.id),
              label: "Session reservation",
              attendance: r.attendance?.checkedInAt,
              actions: [
                {
                  to:
                    "/me/registrations/" +
                    r.registrationId +
                    "#reservation-" +
                    r.id,
                  label:
                    r.status === "CONFIRMED"
                      ? "Manage reservation"
                      : "View details",
                },
                ...(e.status === "CANCELLED" || s.status === "CANCELLED"
                  ? []
                  : [
                      {
                        to: "/events/" + e.id + "#session-" + s.id,
                        label: "View session",
                      },
                    ]),
              ],
            },
          ]
        : [];
    }),
  ]
    .filter(
      (r) =>
        filter === "all" ||
        (filter === "cancelled"
          ? r.status === "CANCELLED"
          : r.status !== "CANCELLED" &&
            (filter === "past" ? r.end <= now : r.end > now)),
    )
    .sort((a, b) => b.start.localeCompare(a.start));
  return (
    <>
      <section className="profile-section">
        <h2>Personal calendar</h2>
        {registeredEvents.map((event, index) => (
          <EventScheduleWarning
            key={event.id}
            event={event}
            conflicts={overlappingEvents(
              event,
              registeredEvents.slice(index + 1),
            )}
          />
        ))}
        <PersonalCalendar now={now} items={entries} />
      </section>
      <section className="profile-section">
        <div className="section-heading">
          <h2>My bookings and reservations</h2>
          <select
            aria-label="Participation period"
            value={filter}
            onChange={(e) => {
              setFilter(e.target.value);
              setPage(0);
            }}
          >
            <option value="all">All records</option>
            <option value="upcoming">Upcoming and ongoing</option>
            <option value="past">Past</option>
            <option value="cancelled">Cancelled</option>
          </select>
        </div>
        {records.length === 0 && <Empty title="No matching bookings" />}
        <div className="profile-records">
          {records.slice(page * 8, page * 8 + 8).map((r) => (
            <article className="surface profile-record" key={r.id}>
              <EventCover event={r.event} />
              <div>
                <small>{r.label}</small>
                <h3>{r.title}</h3>
                <p>
                  {date(r.start, r.zone)} · {time(r.start, r.zone)}
                  {r.location ? " · " + r.location : ""}
                </p>
                <div className="record-status">
                  <Status value={r.status} />
                  {r.attendance && (
                    <span>Checked in · {time(r.attendance, r.zone)}</span>
                  )}
                </div>
              </div>
              <div className="record-actions">
                {r.actions.map((a) => (
                  <Link
                    key={a.label}
                    className="button secondary small-button"
                    to={a.to}
                  >
                    {a.label}
                  </Link>
                ))}
              </div>
            </article>
          ))}
        </div>
        <Pagination
          page={page}
          total={records.length}
          size={8}
          onPage={setPage}
        />
      </section>
      {!!data.waitlist?.length && (
        <section className="profile-section">
          <h2 id="waitlists">Waitlists</h2>
          <div className="profile-records">
            {data.waitlist.map((w) => (
              <article
                className="surface profile-record"
                key={w.eventId + "/" + w.sessionId}
              >
                <EventCover
                  event={{
                    id: w.eventId,
                    type: w.type ?? "CONFERENCE",
                    coverKey: w.coverKey,
                  }}
                />
                <div>
                  <small>
                    {w.sessionTitle ? "Session waitlist" : "Event waitlist"}
                  </small>
                  <h3>{w.sessionTitle ?? w.eventTitle}</h3>
                  {w.startsAt && (
                    <p>
                      {date(w.startsAt, w.timezone)} ·{" "}
                      {time(w.startsAt, w.timezone)}
                      {w.venue ? " · " + w.venue : ""}
                    </p>
                  )}
                </div>
                <div className="record-actions">
                  <Link
                    className="button secondary small-button"
                    to={
                      "/events/" +
                      w.eventId +
                      (w.sessionId ? "#session-" + w.sessionId : "")
                    }
                  >
                    {w.sessionId ? "View session" : "View event"}
                  </Link>
                  <WaitlistControl
                    eventId={w.eventId}
                    sessionId={w.sessionId ?? undefined}
                    joined
                    full={false}
                    eligible={false}
                  />
                </div>
              </article>
            ))}
          </div>
        </section>
      )}
    </>
  );
}
