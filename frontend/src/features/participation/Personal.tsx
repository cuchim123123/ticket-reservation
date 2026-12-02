import { useEffect } from "react";
import { Link, useLocation, useSearchParams } from "react-router-dom";
import { useAction, useRead } from "../../app/state";
import type { MyData, Registration } from "../../api/contracts/types";
import {
  BackLink,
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
import { EventCover } from "../events/EventCover";
const GROUPS_PAGE_SIZE = 10;

export function MyParticipation() {
  const location = useLocation();
  const [, , , detailId] = location.pathname.split("/");
  const detail = detailId && detailId !== "history" ? detailId : undefined;
  const history = detailId === "history";
  const [params, setParams] = useSearchParams();
  const page = Math.max(0, Number.parseInt(params.get("page") ?? "0", 10) || 0);
  const data = useRead("my", {}, !!detail);
  const groups = useRead(
    "registrationGroupsPage",
    { history, page, pageSize: GROUPS_PAGE_SIZE },
    !detail,
  );
  if (detail) {
    const registration = data.data?.registrations.find((r) => r.id === detail);
    return (
      <>
        <BackLink
          fallback="/me/registrations"
          label="Back to registrations"
          from={["/me/registrations", "/me/registrations/history", "/profile"]}
        />
        <PageTitle title="Your registration" />
        <QueryState
          pending={data.isPending}
          error={data.error}
          retry={data.refetch}
        >
          {registration && data.data ? (
            <RegistrationDetail registration={registration} data={data.data} />
          ) : (
            <Empty title="Registration unavailable" />
          )}
        </QueryState>
      </>
    );
  }
  return (
    <>
      <PageTitle title="My registrations">
        <Link className="button secondary" to="/profile#waitlists">
          Manage waitlists
        </Link>
      </PageTitle>
      <nav className="tabs" aria-label="My registrations">
        <Link className={!history ? "active" : ""} to="/me/registrations">
          Current reservations
        </Link>
        <Link
          className={history ? "active" : ""}
          to="/me/registrations/history"
        >
          History
        </Link>
      </nav>
      <QueryState
        pending={groups.isPending}
        error={groups.error}
        retry={groups.refetch}
      >
        <div className="registration-groups">
          {groups.data?.items.map((group) => (
            <article className="surface registration-group" key={group.id}>
              <div className="registration-group-header">
                <EventCover event={group} className="registration-cover" />
                <div>
                  <h2>
                    <Link to={"/events/" + group.id}>{group.title}</Link>
                  </h2>
                  <p>
                    {date(group.startsAt, group.timezone)} ·{" "}
                    {time(group.startsAt, group.timezone)}
                    {group.venues.length ? " · " + group.venues.join(", ") : ""}
                  </p>
                </div>
              </div>
              {group.registrations.map((r) => (
                <div className="booking-line" key={r.id}>
                  <div>
                    {history
                      ? "Registered " + date(r.registeredAt, group.timezone)
                      : "Event registration"}
                    {r.attended ? " · Checked in" : ""}
                    {r.status === "CANCELLED" ? " · Cancelled" : ""}
                  </div>
                  <Link
                    className="button secondary"
                    state={{ back: location.pathname + location.search }}
                    to={"/me/registrations/" + r.id}
                  >
                    {r.status === "CANCELLED" || history
                      ? "Registration details"
                      : "View registration pass"}
                  </Link>
                </div>
              ))}
              {group.reservations.map((r) => (
                <div className="booking-line" key={r.id}>
                  <div>
                    <Link
                      to={"/events/" + group.id + "#session-" + r.sessionId}
                    >
                      {r.title}
                    </Link>
                    <small>
                      {r.startsAt
                        ? date(r.startsAt, group.timezone) +
                          " · " +
                          time(r.startsAt, group.timezone)
                        : ""}
                      {r.room ? " · " + r.room : ""}
                      {r.attended ? " · Checked in" : ""}
                      {r.status === "CANCELLED" ? " · Cancelled" : ""}
                    </small>
                  </div>
                  <Link
                    to={
                      "/me/registrations/" +
                      r.registrationId +
                      "#reservation-" +
                      r.id
                    }
                    state={{ back: location.pathname + location.search }}
                  >
                    Reservation details
                  </Link>
                </div>
              ))}
            </article>
          ))}
        </div>
        {!groups.data?.items.length && (
          <Empty
            title={
              history ? "No participation history" : "No current reservations"
            }
          />
        )}
        <Pagination
          total={groups.data?.total ?? 0}
          page={page}
          size={GROUPS_PAGE_SIZE}
          onPage={(next) => setParams(next ? { page: String(next) } : {})}
        />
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
