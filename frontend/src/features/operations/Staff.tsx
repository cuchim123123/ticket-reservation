import { useState } from "react";
import {
  Link,
  NavLink,
  useLocation,
  useNavigate,
  useParams,
} from "react-router-dom";
import { CheckCircle2, ScanLine, UserCheck } from "lucide-react";
import { useAction, useRead } from "../../app/state";
import type { Workspace } from "../../api/contracts/types";
import {
  Empty,
  ErrorMessage,
  PageTitle,
  Pagination,
  QueryState,
  Save,
  SearchField,
  Status,
} from "../../shared/ui";
import { date, time } from "../../shared/time";
export function StaffAssignment({ data }: { data: Workspace }) {
  const [selected, setSelected] = useState(data.staff.map((x) => x.id)),
    action = useAction("staff", "Staff assignments updated");
  return (
    <section className="surface narrow">
      <h2>Event staff</h2>
      <p className="muted">
        Selected staff can view participant lists and operate this event’s
        check-in desks.
      </p>
      <ErrorMessage error={action.error} />
      <form
        onSubmit={(e) => {
          e.preventDefault();
          void action.run({ eventId: data.event.id, staffIds: selected });
        }}
      >
        <fieldset
          disabled={
            ["COMPLETED", "CANCELLED"].includes(data.event.status) ||
            action.isPending
          }
        >
          {data.eligibleStaff.map((u) => (
            <label className="staff-choice" key={u.id}>
              <input
                type="checkbox"
                checked={selected.includes(u.id)}
                onChange={(e) =>
                  setSelected(
                    e.target.checked
                      ? [...selected, u.id]
                      : selected.filter((x) => x !== u.id),
                  )
                }
              />
              <span className="avatar">
                {u.displayName
                  .split(" ")
                  .map((s) => s[0])
                  .slice(0, 2)
                  .join("")}
              </span>
              <span>
                <strong>{u.displayName}</strong>
                <small>{u.email}</small>
              </span>
            </label>
          ))}
          {!data.eligibleStaff.length && (
            <Empty title="No eligible staff accounts" />
          )}
          <div className="form-actions">
            <Save pending={action.isPending} label="Save assignments" />
          </div>
        </fieldset>
      </form>
    </section>
  );
}
export function ParticipantsPage({ eventId }: { eventId: string }) {
  const q = useRead("participants", { id: eventId }),
    [search, setSearch] = useState(""),
    [status, setStatus] = useState(""),
    [sessionId, setSession] = useState(""),
    [attendance, setAttendance] = useState(""),
    [page, setPage] = useState(0);
  const rows =
    q.data?.registrations
      .flatMap((r) => {
        const res = sessionId
          ? q.data.reservations.filter(
              (x) => x.registrationId === r.id && x.sessionId === sessionId,
            )
          : [null];
        return res.map((x) => ({
          ...r,
          recordStatus: x?.status ?? r.status,
          checkedIn: x ? x.attendance : r.attendance,
        }));
      })
      .filter(
        (r) =>
          (r.displayName + r.email + r.code)
            .toLowerCase()
            .includes(search.toLowerCase()) &&
          (!status || r.recordStatus === status) &&
          (!attendance || (attendance === "yes") === !!r.checkedIn),
      ) ?? [];
  return (
    <QueryState pending={q.isPending} error={q.error} retry={q.refetch}>
      <div className="section-heading">
        <h2>Participants & attendance</h2>
        <button
          className="button secondary"
          disabled={q.isFetching}
          onClick={() => void q.refetch()}
        >
          Refresh list
        </button>
      </div>
      <section className="surface">
        <div className="filters">
          <SearchField
            value={search}
            placeholder="Search name, email or code"
            onChange={(s) => {
              setSearch(s);
              setPage(0);
            }}
          />
          <select
            aria-label="Participant session"
            value={sessionId}
            onChange={(e) => {
              setSession(e.target.value);
              setPage(0);
            }}
          >
            <option value="">Event registrations</option>
            {q.data?.sessions
              .filter((s) => s.mode === "RESERVATION_REQUIRED")
              .map((s) => (
                <option key={s.id} value={s.id}>
                  {s.title}
                </option>
              ))}
          </select>
          <select
            aria-label="Participant status"
            value={status}
            onChange={(e) => {
              setStatus(e.target.value);
              setPage(0);
            }}
          >
            <option value="">All statuses</option>
            <option>CONFIRMED</option>
            <option>CANCELLED</option>
          </select>
          <select
            aria-label="Attendance filter"
            value={attendance}
            onChange={(e) => {
              setAttendance(e.target.value);
              setPage(0);
            }}
          >
            <option value="">All attendance</option>
            <option value="yes">Checked in</option>
            <option value="no">Not checked in</option>
          </select>
        </div>
        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                <th>Attendee</th>
                <th>Email</th>
                <th>Admission</th>
                <th>Attendance</th>
                <th>Event code</th>
              </tr>
            </thead>
            <tbody>
              {rows.slice(page * 10, page * 10 + 10).map((r, i) => (
                <tr key={r.id + "-" + i}>
                  <td>
                    <strong>{r.displayName}</strong>
                  </td>
                  <td>{r.email}</td>
                  <td>
                    <Status value={r.recordStatus} />
                  </td>
                  <td>
                    {r.checkedIn ? (
                      <span className="attendance-time">
                        <CheckCircle2 size={15} />
                        {time(r.checkedIn.checkedInAt)}
                      </span>
                    ) : (
                      "Not checked in"
                    )}
                  </td>
                  <td>
                    <code>
                      {r.status === "CONFIRMED"
                        ? r.code || "Restricted"
                        : "Cancelled"}
                    </code>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {!rows.length && (
          <Empty title="No matching participants">
            <button
              className="button secondary"
              onClick={() => {
                setSearch("");
                setStatus("");
                setAttendance("");
                setSession("");
              }}
            >
              Clear filters
            </button>
          </Empty>
        )}
        <Pagination page={page} total={rows.length} onPage={setPage} />
      </section>
    </QueryState>
  );
}
export function StaffPage() {
  const { eid, "*": rest } = useParams(),
    q = useRead("operationEvent", { id: eid }),
    location = useLocation(),
    navigate = useNavigate();
  const root = "/staff/events/" + eid;
  const sid = location.pathname.match(/\/sessions\/([^/]+)\/check-in/)?.[1];
  const sessionDesk = rest?.startsWith("sessions"),
    participants = rest === "attendees";
  return (
    <QueryState pending={q.isPending} error={q.error} retry={q.refetch}>
      {q.data && (
        <>
          <Link className="breadcrumb" to="/staff/events">
            Assigned events
          </Link>
          <PageTitle
            eyebrow={
              date(q.data.event.startsAt, q.data.event.timezone) +
              " · " +
              q.data.event.timezone
            }
            title={q.data.event.title}
          >
            <Status value={q.data.event.status} />
          </PageTitle>
          <nav className="tabs" aria-label="Check-in desks">
            <NavLink to={root + "/check-in"}>Event check-in</NavLink>
            <Link
              className={sessionDesk ? "active" : ""}
              to={root + "/sessions"}
            >
              Reserved session check-in
            </Link>
            <NavLink to={root + "/attendees"}>
              Participants & attendance
            </NavLink>
          </nav>
          {participants ? (
            <ParticipantsPage eventId={eid!} />
          ) : sessionDesk ? (
            <>
              <div className="filters">
                <select
                  aria-label="Select check-in session"
                  value={sid ?? ""}
                  onChange={(e) => {
                    if (e.target.value)
                      navigate(
                        root + "/sessions/" + e.target.value + "/check-in",
                      );
                  }}
                >
                  <option value="">Choose a reserved session</option>
                  {q.data.sessions
                    .filter((s) => s.mode === "RESERVATION_REQUIRED")
                    .map((s) => (
                      <option key={s.id} value={s.id}>
                        {s.title} · {time(s.startsAt, q.data.event.timezone)}
                      </option>
                    ))}
                </select>
              </div>
              {sid ? (
                <CheckIn key={sid} eventId={eid!} sessionId={sid} />
              ) : (
                <Empty title="Choose a reserved session">
                  <p>
                    Event attendance must be recorded before reserved-session
                    check-in.
                  </p>
                </Empty>
              )}
            </>
          ) : (
            <CheckIn key="event" eventId={eid!} />
          )}
        </>
      )}
    </QueryState>
  );
}
function CheckIn({
  eventId,
  sessionId,
}: {
  eventId: string;
  sessionId?: string;
}) {
  const q = useRead("operationEvent", { id: eventId }),
    [code, setCode] = useState(""),
    action = useAction("checkIn", "");
  const session = q.data?.sessions.find((s) => s.id === sessionId);
  const event = q.data?.event,
    zone = event?.timezone;
  return (
    <section className="desk-layout">
      <div className="surface checkin-panel">
        <span className="desk-icon">
          <ScanLine size={30} />
        </span>
        <h2>{session?.title ?? "Event check-in"}</h2>
        <p className="muted">
          {session
            ? q.data?.rooms.find((r) => r.id === session.roomId)?.name + " · "
            : ""}
          {time(session?.startsAt ?? event?.startsAt ?? null, zone)}–
          {time(session?.endsAt ?? event?.endsAt ?? null, zone)}
        </p>
        <p>Enter the attendee’s event registration code.</p>
        <ErrorMessage error={action.error} />
        {action.error?.message.includes("event check-in") && (
          <Link to={"/staff/events/" + eventId + "/check-in"}>
            Open event check-in
          </Link>
        )}
        <form
          onSubmit={async (e) => {
            e.preventDefault();
            await action.run({ eventId, sessionId, code });
            document.getElementById("checkin-code")?.focus();
          }}
        >
          <label htmlFor="checkin-code">Registration code</label>
          <input
            className="code-input"
            id="checkin-code"
            required
            autoComplete="off"
            autoCapitalize="characters"
            spellCheck={false}
            value={code}
            onChange={(e) => {
              setCode(e.target.value);
              action.reset();
            }}
            placeholder="EC-…"
          />
          <button
            className="button primary full"
            disabled={action.isPending || (!!sessionId && !session)}
          >
            <UserCheck size={18} />
            {action.isPending ? "Checking…" : "Check in attendee"}
          </button>
        </form>
        <p className="small muted">
          New check-in opens 30 minutes before start and closes at the end. An
          existing record can be looked up after the window.
        </p>
      </div>
      <div>
        {action.data ? (
          <div className="checkin-success" role="status">
            <CheckCircle2 size={38} />
            <span>
              {action.data.outcome === "EXISTING"
                ? "Already checked in"
                : "Check-in recorded"}
            </span>
            <h2>{action.data.displayName}</h2>
            <strong>{time(action.data.checkedInAt, zone)}</strong>
            <p>
              {date(action.data.checkedInAt, zone)} · {zone}
            </p>
            <p>
              {session ? "Reserved session attendance" : "Event attendance"}
            </p>
          </div>
        ) : (
          <div className="desk-ready">
            <UserCheck size={38} />
            <h3>Ready for your next attendee</h3>
            <p>Confirmation will appear here.</p>
          </div>
        )}
      </div>
    </section>
  );
}
