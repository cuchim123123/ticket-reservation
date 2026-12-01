import { useEffect, useState } from "react";
import { Link, useLocation } from "react-router-dom";
import { Bookmark, CalendarDays, CheckCircle2, Ticket } from "lucide-react";
import { useAction, useRead } from "../../app/state";
import type { MyData, Registration } from "../../api/contracts/types";
import {
  Confirm,
  Empty,
  ErrorMessage,
  PageTitle,
  Pagination,
  QueryState,
  Status,
} from "../../shared/ui";
import { date, time } from "../../shared/time";
import { SessionActions } from "./Actions";
import { RegistrationPass } from "./RegistrationPass";
import { PersonalWaitlist } from "./Waitlist";
export function MyParticipation() {
  const q = useRead("my"),
    location = useLocation(),
    [filter, setFilter] = useState(""),
    [page, setPage] = useState(0);
  const selected = location.pathname.startsWith("/me/registrations/")
    ? location.pathname.split("/")[3]
    : undefined;
  const reservationView = location.pathname === "/me/reservations";
  const rows =
    q.data?.registrations
      .filter((x) => !filter || x.status === filter)
      .sort((a, b) => b.id.localeCompare(a.id)) ?? [];
  const detail = q.data?.registrations.find((x) => x.id === selected);
  return (
    <>
      <PageTitle
        eyebrow="Your event space"
        title={selected ? "Your registration" : "My registrations"}
        description={
          selected ? undefined : "Your places, codes and session reservations."
        }
      >
        <Link className="button secondary" to="/events">
          Explore events
        </Link>
      </PageTitle>
      <QueryState pending={q.isPending} error={q.error} retry={q.refetch}>
        {q.data &&
          (selected ? (
            detail ? (
              <RegistrationDetail registration={detail} data={q.data} />
            ) : (
              <Empty title="Registration unavailable" />
            )
          ) : (
            <>
              <div className="tabs">
                <Link
                  className={!reservationView ? "active" : ""}
                  to="/me/registrations"
                >
                  Event registrations
                </Link>
                <Link
                  className={reservationView ? "active" : ""}
                  to="/me/reservations"
                >
                  Session reservations
                </Link>
              </div>
              {!reservationView ? (
                <>
                  <div className="filters">
                    <select
                      aria-label="Registration status"
                      value={filter}
                      onChange={(e) => {
                        setFilter(e.target.value);
                        setPage(0);
                      }}
                    >
                      <option value="">All registrations</option>
                      <option>CONFIRMED</option>
                      <option>CANCELLED</option>
                    </select>
                  </div>
                  <div className="participation-list">
                    {rows.slice(page * 10, page * 10 + 10).map((r) => {
                      const e = q.data.events.find((e) => e.id === r.eventId);
                      return (
                        <Link
                          className="participation-row"
                          key={r.id}
                          to={"/me/registrations/" + r.id}
                        >
                          <span className="resource-icon">
                            <Ticket size={23} />
                          </span>
                          <div>
                            <strong>{e?.title}</strong>
                            <p>
                              {e && date(e.startsAt, e.timezone)} ·{" "}
                              {r.attendance
                                ? "Checked in"
                                : "Event registration"}
                            </p>
                          </div>
                          <Status value={r.status} />
                          <span className="text-link">View details</span>
                        </Link>
                      );
                    })}
                  </div>
                  <PersonalWaitlist entries={q.data.waitlist ?? []} />
                  {!rows.length && !q.data.waitlist?.length && (
                    <Empty title="No registrations yet">
                      <Link to="/events">Find an event</Link>
                    </Empty>
                  )}
                  <Pagination
                    total={rows.length}
                    page={page}
                    onPage={setPage}
                  />
                </>
              ) : (
                <ReservationList data={q.data} />
              )}
            </>
          ))}
      </QueryState>
    </>
  );
}
function RegistrationDetail({
  registration: r,
  data,
}: {
  registration: Registration;
  data: MyData;
}) {
  const event = data.events.find((e) => e.id === r.eventId)!,
    cancel = useAction(
      "cancelRegistration",
      "Registration and active reservations cancelled",
    ),
    meta = useRead("meta");
  const eligible =
    r.status === "CONFIRMED" &&
    !r.attendance &&
    (meta.data?.now ?? "") < event.cancellationDeadline &&
    event.status === "PUBLISHED";
  return (
    <>
      <Link className="breadcrumb" to="/me/registrations">
        All registrations
      </Link>
      <div className="registration-detail-grid">
        <section className="surface">
          <h2>Registration details</h2>
          <dl className="detail-list">
            <div>
              <dt>Registered</dt>
              <dd>
                {date(r.registeredAt, event.timezone)} ·{" "}
                {time(r.registeredAt, event.timezone)}
              </dd>
            </div>
            <div>
              <dt>Event attendance</dt>
              <dd>
                {r.attendance
                  ? "Checked in at " +
                    time(r.attendance.checkedInAt, event.timezone)
                  : "No check-in recorded"}
              </dd>
            </div>
            {r.cancelledAt && (
              <div>
                <dt>Cancelled</dt>
                <dd>{date(r.cancelledAt, event.timezone)}</dd>
              </div>
            )}
          </dl>
          {event.status !== "CANCELLED" && (
            <Link className="button secondary" to={"/events/" + event.id}>
              Open event programme
            </Link>
          )}
          <ErrorMessage error={cancel.error} />
          {eligible ? (
            <div className="editor-section">
              <Confirm
                danger
                pending={cancel.isPending}
                label="Cancel registration"
                title="Cancel your event registration?"
                onConfirm={() => cancel.run({ id: r.id })}
              >
                All active session reservations for this registration will also
                be cancelled. Your previous bookmarks will leave your active
                agenda.
              </Confirm>
            </div>
          ) : (
            r.status === "CONFIRMED" && (
              <p className="small muted">
                Cancellation closes{" "}
                {date(event.cancellationDeadline, event.timezone)} at{" "}
                {time(event.cancellationDeadline, event.timezone)}, or at event
                check-in.
              </p>
            )
          )}
        </section>
        <RegistrationPass
          event={event}
          venues={data.venues.filter((v) =>
            data.rooms.some(
              (room) =>
                room.venueId === v.id &&
                data.sessions.some(
                  (session) =>
                    session.eventId === event.id && session.roomId === room.id,
                ),
            ),
          )}
          code={r.code}
          cancelled={r.status === "CANCELLED"}
          checkedInAt={r.attendance?.checkedInAt}
        />
      </div>
      <div className="section-heading">
        <h2>Session reservations</h2>
      </div>
      <ReservationList data={data} registrationId={r.id} />
    </>
  );
}
function ReservationList({
  data,
  registrationId,
}: {
  data: MyData;
  registrationId?: string;
}) {
  const { hash } = useLocation();
  useEffect(() => {
    if (hash.startsWith("#reservation-")) {
      const target = document.getElementById(hash.slice(1));
      target?.scrollIntoView({ block: "center" });
      target?.focus({ preventScroll: true });
    }
  }, [hash, data.reservations]);
  const rows = data.reservations.filter(
    (x) => !registrationId || x.registrationId === registrationId,
  );
  return (
    <div className="participation-list">
      {rows.map((r) => {
        const session = data.sessions.find((s) => s.id === r.sessionId),
          event = data.events.find((e) => e.id === r.eventId);
        return (
          <article
            className="surface reservation-row"
            id={"reservation-" + r.id}
            tabIndex={-1}
            data-linked-record={
              hash === "#reservation-" + r.id ? "true" : undefined
            }
            key={r.id}
          >
            <div className="section-heading">
              <div>
                <h3>{session?.title}</h3>
                <Link to={"/me/registrations/" + r.registrationId}>
                  {event?.title}
                </Link>
              </div>
              <Status value={r.status} />
            </div>
            <p>
              {event && session?.startsAt && (
                <>
                  {date(session.startsAt, event.timezone)} ·{" "}
                  {time(session.startsAt, event.timezone)}–
                  {time(session.endsAt, event.timezone)}
                </>
              )}
            </p>
            {r.attendance && (
              <p className="reserved-label">
                Checked in at {time(r.attendance.checkedInAt, event?.timezone)}
              </p>
            )}
            {r.status === "CONFIRMED" && session && event && (
              <SessionActions event={event} session={session} />
            )}
          </article>
        );
      })}
      {!rows.length && (
        <Empty title="No session reservations">
          <p className="muted">Reserve a workshop from its event programme.</p>
        </Empty>
      )}
    </div>
  );
}
export function PersonalAgenda() {
  const q = useRead("my"),
    [eventId, setEvent] = useState("");
  const active =
    q.data?.registrations.filter((r) => r.status === "CONFIRMED") ?? [];
  const entries =
    q.data?.sessions
      .filter(
        (s) =>
          (!eventId || s.eventId === eventId) &&
          active.some(
            (r) =>
              r.eventId === s.eventId &&
              (q.data.reservations.some(
                (x) =>
                  x.registrationId === r.id &&
                  x.sessionId === s.id &&
                  x.status === "CONFIRMED",
              ) ||
                q.data.bookmarks.some(
                  (x) => x.registrationId === r.id && x.sessionId === s.id,
                )),
          ),
      )
      .sort((a, b) => (a.startsAt ?? "").localeCompare(b.startsAt ?? "")) ?? [];
  return (
    <>
      <PageTitle
        eyebrow="Your event space"
        title="Personal agenda"
        description="Your reserved places and saved sessions, together."
      />
      <QueryState pending={q.isPending} error={q.error} retry={q.refetch}>
        <div className="filters">
          <select
            aria-label="Agenda event"
            value={eventId}
            onChange={(e) => setEvent(e.target.value)}
          >
            <option value="">All events</option>
            {q.data?.events
              .filter((e) => active.some((r) => r.eventId === e.id))
              .map((e) => (
                <option value={e.id} key={e.id}>
                  {e.title}
                </option>
              ))}
          </select>
        </div>
        <div className="personal-agenda">
          {entries.map((s) => {
            const e = q.data!.events.find((x) => x.id === s.eventId)!,
              reserved = q.data!.reservations.some(
                (x) => x.sessionId === s.id && x.status === "CONFIRMED",
              ),
              bookmarked = q.data!.bookmarks.some((b) => b.sessionId === s.id);
            return (
              <article className="agenda-row" key={s.id}>
                <div className="agenda-time">
                  <CalendarDays size={20} />
                  <span>{s.startsAt && date(s.startsAt, e.timezone)}</span>
                  <strong>{time(s.startsAt, e.timezone)}</strong>
                </div>
                <div className="agenda-content">
                  <div className="session-title-line">
                    <h3>{s.title}</h3>
                    <Status
                      value={s.status === "CANCELLED" ? "UNAVAILABLE" : s.mode}
                    />
                  </div>
                  <Link to={"/events/" + e.id}>{e.title}</Link>
                  <p className="small muted">
                    {q.data!.rooms.find((r) => r.id === s.roomId)?.name} ·{" "}
                    {time(s.startsAt, e.timezone)}–{time(s.endsAt, e.timezone)}{" "}
                    · {e.timezone}
                  </p>
                  <div className="agenda-source">
                    {reserved && (
                      <span>
                        <CheckCircle2 size={14} />
                        Reserved
                      </span>
                    )}
                    {bookmarked && (
                      <span>
                        <Bookmark size={14} />
                        Bookmarked
                      </span>
                    )}
                  </div>
                  <SessionActions session={s} event={e} />
                </div>
              </article>
            );
          })}
        </div>
        {!entries.length && (
          <Empty title="Make room for your next idea">
            <Link className="button primary" to="/events">
              Explore event programmes
            </Link>
          </Empty>
        )}
      </QueryState>
    </>
  );
}
export function Notices() {
  const [filter, setFilter] = useState(false),
    [page, setPage] = useState(0);
  const q = useRead("noticesPage", {
      page,
      pageSize: 10,
      unread: filter ? "true" : "",
      sort: "-createdAt",
    }),
    my = useRead("my"),
    read = useAction("readNotice", "Marked as read");
  const rows = q.data?.items ?? [];
  return (
    <>
      <PageTitle
        eyebrow="Your event space"
        title="Notifications"
        description="Updates about your events and reservations."
      />
      <label className="check">
        <input
          type="checkbox"
          checked={filter}
          onChange={(e) => {
            setFilter(e.target.checked);
            setPage(0);
          }}
        />
        Unread only
      </label>
      <ErrorMessage error={read.error} />
      <QueryState pending={q.isPending} error={q.error} retry={q.refetch}>
        <div className="notification-list">
          {rows.map((n) => {
            const parent = my.data?.registrations.find(
              (r) => r.eventId === n.eventId,
            );
            return (
              <article
                className={"notification-row " + (!n.readAt ? "unread" : "")}
                key={n.id}
              >
                <span className="notification-dot" />
                <div>
                  <h3>{n.title}</h3>
                  <p>{n.message}</p>
                  <small>
                    {date(n.createdAt)} · {time(n.createdAt)}
                  </small>
                  {parent && (
                    <Link to={"/me/registrations/" + parent.id}>
                      View registration
                    </Link>
                  )}
                </div>
                {!n.readAt && (
                  <button
                    className="button secondary small-button"
                    disabled={read.isPending}
                    onClick={() => void read.run({ id: n.id })}
                  >
                    Mark as read
                  </button>
                )}
              </article>
            );
          })}
        </div>
        {!rows.length && (
          <Empty title={filter ? "You’re all caught up" : "No notifications"} />
        )}
        <Pagination page={page} total={q.data?.total ?? 0} onPage={setPage} />
      </QueryState>
    </>
  );
}
