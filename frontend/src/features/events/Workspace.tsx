import { Link, NavLink, useLocation, useParams } from "react-router-dom";
import { CalendarDays, MapPin, Users } from "lucide-react";
import { useAction, useRead } from "../../app/state";
import type { Workspace } from "../../api/contracts/types";
import {
  BackLink,
  Confirm,
  ErrorMessage,
  PageTitle,
  QueryState,
  Status,
} from "../../shared/ui";
import { date, time } from "../../shared/time";
import { SchedulePage } from "../schedule/Schedule";
import { StaffAssignment, ParticipantsPage } from "../operations/Staff";
import { ReportPage } from "../reports/Report";
import { WaitlistCounts } from "../participation/Waitlist";
export function WorkspacePage() {
  const { eid } = useParams(),
    q = useRead("workspace", { id: eid }),
    location = useLocation();
  const root = "/organizer/events/" + eid,
    tab =
      location.pathname.slice(root.length).split("/").filter(Boolean)[0] ?? "";
  return (
    <QueryState pending={q.isPending} error={q.error} retry={q.refetch}>
      {q.data && (
        <>
          <BackLink
            label="Back to my events"
            fallback="/organizer/events"
            from={["/organizer/events", "/organizer/calendar"]}
          />
          <PageTitle
            eyebrow={
              date(q.data.event.startsAt, q.data.event.timezone) +
              " · " +
              q.data.event.timezone
            }
            title={q.data.event.title}
          >
            <Status value={q.data.event.status} />
            <Link className="button secondary" to={root + "/edit"}>
              Edit event
            </Link>
          </PageTitle>
          <nav className="tabs" aria-label="Event workspace">
            {[
              ["", "Overview"],
              ["schedule", "Sessions & schedule"],
              ["staff", "Staff"],
              ["attendees", "Attendees"],
              ["report", "Reports"],
            ].map(([path, text]) => (
              <NavLink
                key={path}
                end={!path}
                state={location.state}
                to={root + (path ? "/" + path : "")}
              >
                {text}
              </NavLink>
            ))}
          </nav>
          {tab === "schedule" ? (
            <SchedulePage data={q.data} />
          ) : tab === "staff" ? (
            <StaffAssignment data={q.data} />
          ) : tab === "attendees" ? (
            <>
              <ParticipantsPage eventId={eid!} sessions={q.data.sessions} />
              <WaitlistCounts eventId={eid!} sessions={q.data.sessions} />
            </>
          ) : tab === "report" ? (
            <ReportPage eventId={eid!} />
          ) : (
            <Overview data={q.data} />
          )}
        </>
      )}
    </QueryState>
  );
}
function Overview({ data }: { data: Workspace }) {
  const e = data.event,
    action = useAction(
      "lifecycle",
      ({ action }) =>
        ({
          publish: "Event published",
          start: "Event started",
          complete: "Event completed",
          cancel: "Event cancelled",
        })[action],
    ),
    meta = useRead("meta"),
    now = meta.data?.now ?? "";
  const alive = !["CANCELLED", "COMPLETED"].includes(e.status);
  return (
    <>
      <ErrorMessage error={action.error} />
      <div className="overview-stats">
        <div>
          <CalendarDays size={21} />
          <span>Event time</span>
          <strong>
            {time(e.startsAt, e.timezone)}–{time(e.endsAt, e.timezone)}
          </strong>
        </div>
        <div>
          <Users size={21} />
          <span>Confirmed registrations</span>
          <strong>
            {data.confirmed}
            <small> / {e.capacity}</small>
          </strong>
        </div>
        <div>
          <MapPin size={21} />
          <span>Sessions scheduled</span>
          <strong>
            {data.sessions.filter((x) => x.status === "SCHEDULED").length}
            <small>
              {" "}
              / {data.sessions.filter((x) => x.status !== "CANCELLED").length}
            </small>
          </strong>
        </div>
      </div>
      <div className="overview-grid">
        <section className="surface">
          <h2>Event overview</h2>
          <p>{e.description || "Add an event description from Edit event."}</p>
          <dl className="detail-list">
            <div>
              <dt>Registration opens</dt>
              <dd>
                {date(e.registrationOpensAt, e.timezone)} ·{" "}
                {time(e.registrationOpensAt, e.timezone)}
              </dd>
            </div>
            <div>
              <dt>Registration closes</dt>
              <dd>
                {date(e.registrationClosesAt, e.timezone)} ·{" "}
                {time(e.registrationClosesAt, e.timezone)}
              </dd>
            </div>
            <div>
              <dt>Cancellation deadline</dt>
              <dd>
                {date(e.cancellationDeadline, e.timezone)} ·{" "}
                {time(e.cancellationDeadline, e.timezone)}
              </dd>
            </div>
            <div>
              <dt>Locations</dt>
              <dd>
                {[
                  ...new Set(
                    data.sessions
                      .filter((x) => x.status === "SCHEDULED")
                      .map(
                        (x) =>
                          data.rooms.find((r) => r.id === x.roomId)?.venueId,
                      ),
                  ),
                ]
                  .map((id) => data.venues.find((x) => x.id === id)?.name)
                  .filter(Boolean)
                  .join(" + ") || "No rooms scheduled"}
              </dd>
            </div>
          </dl>
        </section>
        <section className="surface lifecycle">
          <h2>Event lifecycle</h2>
          <div className="lifecycle-steps">
            {["DRAFT", "PUBLISHED", "ONGOING", "COMPLETED"].map((status, i) => (
              <div
                key={status}
                className={status === e.status ? "current" : ""}
              >
                <span>{i + 1}</span>
                {status.toLowerCase()}
              </div>
            ))}
          </div>
          <div className="lifecycle-actions">
            {e.status === "DRAFT" && (
              <button
                disabled={action.isPending}
                className="button primary"
                onClick={() => void action.run({ id: e.id, action: "publish" })}
              >
                Publish event
              </button>
            )}
            {e.status === "PUBLISHED" && (
              <button
                disabled={
                  action.isPending || now < e.startsAt || now >= e.endsAt
                }
                className="button primary"
                onClick={() => void action.run({ id: e.id, action: "start" })}
              >
                Start event
              </button>
            )}
            {["PUBLISHED", "ONGOING"].includes(e.status) && (
              <button
                disabled={action.isPending || now < e.endsAt}
                className="button secondary"
                onClick={() =>
                  void action.run({ id: e.id, action: "complete" })
                }
              >
                Complete event
              </button>
            )}
            {alive && e.status !== "ONGOING" && (
              <Confirm
                danger
                pending={action.isPending}
                label="Cancel event"
                title="Cancel this event?"
                onConfirm={() => action.run({ id: e.id, action: "cancel" })}
              >
                All sessions, active registrations and reservations will be
                cancelled. Attendance and history are retained.
              </Confirm>
            )}
          </div>
          <p className="muted">
            {e.status === "DRAFT"
              ? "Schedule every active session, then publish to open discovery."
              : e.status === "PUBLISHED"
                ? "Start during the event interval. Complete at or after the end."
                : e.status === "CANCELLED"
                  ? "This event is cancelled. Historical records remain available."
                  : "Changes and admission follow the event’s configured windows."}
          </p>
        </section>
      </div>
    </>
  );
}
