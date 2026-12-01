import { Link, useLocation, useNavigate } from "react-router-dom";
import { useState } from "react";
import { CalendarDays, List, Plus } from "lucide-react";
import type { Workspace } from "../../api/contracts/types";
import { day, localInput, date, time } from "../../shared/time";
import { Empty, Status } from "../../shared/ui";
import { Agenda } from "./Agenda";
import { SessionEditor } from "./SessionEditor";
export function SchedulePage({ data }: { data: Workspace }) {
  const e = data.event,
    root = "/organizer/events/" + e.id + "/schedule",
    location = useLocation(),
    navigate = useNavigate();
  const selection = location.pathname
    .slice(root.length)
    .split("/")
    .filter(Boolean)[0];
  const [view, setView] = useState<"timetable" | "agenda">(() =>
      matchMedia("(max-width: 700px)").matches ? "agenda" : "timetable",
    ),
    [selectedDay, setDay] = useState(day(e.startsAt, e.timezone)),
    [roomId, setRoom] = useState("");
  const days: string[] = [];
  for (
    let t = Date.parse(e.startsAt);
    t <= Date.parse(e.endsAt) && days.length < 366;
    t += 86400000
  )
    days.push(day(new Date(t).toISOString(), e.timezone));
  const last = day(e.endsAt, e.timezone);
  if (!days.includes(last)) days.push(last);
  const sessions = data.sessions.filter(
    (x) =>
      x.status === "SCHEDULED" &&
      x.startsAt &&
      day(x.startsAt, e.timezone) === selectedDay,
  );
  const roomRows = data.rooms.filter((r) => !roomId || r.id === roomId);
  const draft = data.sessions.filter((x) => x.status === "DRAFT");
  const hours = sessions.flatMap((x) => [
    Number(localInput(x.startsAt, e.timezone).slice(11, 13)),
    Number(localInput(x.endsAt, e.timezone).slice(11, 13)) + 1,
  ]);
  const firstHour = Math.min(8, ...hours),
    endHour = Math.max(17, ...hours),
    scale = 112;
  const minutes = (instant: string) => {
    const local = localInput(instant, e.timezone);
    return Number(local.slice(11, 13)) * 60 + Number(local.slice(14, 16));
  };
  return (
    <>
      <div className="section-heading">
        <div>
          <h2>Sessions & schedule</h2>
          <p className="muted small">
            Room allocations and speakers, on one shared timeline.
          </p>
        </div>
        <Link className="button primary" to={root + "/new"}>
          <Plus size={17} />
          Add session
        </Link>
      </div>
      <div className="schedule-toolbar">
        <div className="filters">
          <select
            aria-label="Schedule day"
            value={selectedDay}
            onChange={(x) => setDay(x.target.value)}
          >
            {days.map((d) => (
              <option key={d} value={d}>
                {date(d + "T12:00:00Z", e.timezone)}
              </option>
            ))}
          </select>
          <select
            aria-label="Schedule room"
            value={roomId}
            onChange={(x) => setRoom(x.target.value)}
          >
            <option value="">All rooms</option>
            {data.rooms.map((r) => (
              <option key={r.id} value={r.id}>
                {r.name}
              </option>
            ))}
          </select>
        </div>
        <div className="segmented" aria-label="Schedule view">
          <button
            aria-pressed={view === "timetable"}
            onClick={() => setView("timetable")}
          >
            <CalendarDays size={16} />
            Timetable
          </button>
          <button
            aria-pressed={view === "agenda"}
            onClick={() => setView("agenda")}
          >
            <List size={16} />
            Agenda
          </button>
        </div>
      </div>
      <div className={"schedule-layout " + (selection ? "with-editor" : "")}>
        <div className="schedule-main">
          <div className="unscheduled">
            <strong>
              Unscheduled <span>{draft.length}</span>
            </strong>
            <div>
              {draft.map((x) => (
                <Link key={x.id} to={root + "/" + x.id}>
                  {x.title}
                  <Plus size={14} />
                </Link>
              ))}
              {!draft.length && (
                <span className="muted">
                  All active sessions are on the schedule.
                </span>
              )}
            </div>
          </div>
          {view === "agenda" ? (
            <Agenda data={data} onSelect={(id) => navigate(root + "/" + id)} />
          ) : (
            <>
              <p className="schedule-zone">
                {e.timezone} · Select a session to edit
              </p>
              <div className="timetable-scroll">
                <div
                  className="timetable"
                  style={{ minWidth: 85 + roomRows.length * 210 }}
                >
                  <div
                    className="room-head"
                    style={{
                      gridTemplateColumns:
                        "70px repeat(" +
                        roomRows.length +
                        ", minmax(210px, 1fr))",
                    }}
                  >
                    <div>Time</div>
                    {roomRows.map((r) => (
                      <div key={r.id}>
                        <strong>{r.name}</strong>
                        <small>
                          {data.venues.find((v) => v.id === r.venueId)?.name} ·{" "}
                          {r.capacity} places
                        </small>
                      </div>
                    ))}
                  </div>
                  <div
                    className="time-grid"
                    style={{
                      height: (endHour - firstHour) * scale,
                      gridTemplateColumns:
                        "70px repeat(" +
                        roomRows.length +
                        ", minmax(210px, 1fr))",
                    }}
                  >
                    <div className="time-axis">
                      {Array.from({ length: endHour - firstHour }, (_, i) => (
                        <span key={i} style={{ top: i * scale }}>
                          {String(firstHour + i).padStart(2, "0")}:00
                        </span>
                      ))}
                    </div>
                    {roomRows.map((r) => (
                      <div
                        className="room-track"
                        key={r.id}
                        style={{ backgroundSize: "100% " + scale + "px" }}
                      >
                        {sessions
                          .filter((x) => x.roomId === r.id)
                          .map((x) => (
                            <button
                              key={x.id}
                              className={
                                "session-block " +
                                (x.mode === "OPEN"
                                  ? "open-block"
                                  : "reserved-block") +
                                (selection === x.id ? " selected" : "")
                              }
                              style={{
                                top:
                                  (minutes(x.startsAt!) / 60 - firstHour) *
                                  scale,
                                height: Math.max(
                                  48,
                                  ((Date.parse(x.endsAt!) -
                                    Date.parse(x.startsAt!)) /
                                    3600000) *
                                    scale,
                                ),
                              }}
                              onClick={() => navigate(root + "/" + x.id)}
                            >
                              <span className="block-time">
                                {time(x.startsAt, e.timezone)}–
                                {time(x.endsAt, e.timezone)}
                              </span>
                              <strong>{x.title}</strong>
                              <span>
                                {x.speakerIds
                                  .map(
                                    (id) =>
                                      data.speakers.find((p) => p.id === id)
                                        ?.name,
                                  )
                                  .join(", ") || "No speakers"}
                              </span>
                              <span>
                                {x.mode === "OPEN"
                                  ? "Open · cap " + x.capacity
                                  : `Reserved · ${data.counts[x.id] ?? 0}/${x.capacity}`}
                              </span>
                            </button>
                          ))}
                      </div>
                    ))}
                  </div>
                </div>
              </div>
              {!sessions.length && (
                <Empty title="No scheduled sessions on this day">
                  <p>Choose a session from the unscheduled queue.</p>
                </Empty>
              )}
            </>
          )}
          {data.sessions.some((x) => x.status === "CANCELLED") && (
            <details className="cancelled-list">
              <summary>Cancelled sessions</summary>
              {data.sessions
                .filter((x) => x.status === "CANCELLED")
                .map((x) => (
                  <div key={x.id}>
                    {x.title} <Status value="CANCELLED" />
                  </div>
                ))}
            </details>
          )}
        </div>
        {selection &&
          (selection === "new" ||
          data.sessions.some((x) => x.id === selection) ? (
            <SessionEditor
              key={selection}
              data={data}
              session={data.sessions.find((x) => x.id === selection)}
              close={() => navigate(root)}
              saved={(id) => navigate(root + "/" + id)}
            />
          ) : (
            <Empty title="Session unavailable" />
          ))}
      </div>
    </>
  );
}
