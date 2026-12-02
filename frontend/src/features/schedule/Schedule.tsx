import { Link, useLocation, useNavigate } from "react-router-dom";
import { useEffect, useState } from "react";
import {
  CalendarDays,
  ChevronLeft,
  ChevronRight,
  List,
  Plus,
} from "lucide-react";
import type { Workspace } from "../../api/contracts/types";
import {
  day,
  timetableDays,
  dayBounds,
  clipSession,
  date,
  time,
} from "../../shared/time";
import { Empty, Status } from "../../shared/ui";
import { Agenda } from "./Agenda";
import { SessionEditor } from "./SessionEditor";
import { useRead } from "../../app/state";
import { overlapLanes } from "../calendar/layout";
export function SchedulePage({ data }: { data: Workspace }) {
  const meta = useRead("meta");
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
    [selectedRoom, setRoom] = useState("");
  const scheduledSessions = data.sessions.filter(
    (s) => s.status === "SCHEDULED",
  );
  const scheduledRoomIds = new Set(scheduledSessions.map((s) => s.roomId));
  const eventRooms = data.rooms.filter((r) => scheduledRoomIds.has(r.id));
  const roomId = eventRooms.some((r) => r.id === selectedRoom)
    ? selectedRoom
    : "";
  useEffect(() => {
    if (selectedRoom !== roomId) setRoom(roomId);
  }, [selectedRoom, roomId]);
  const selectedStart = data.sessions.find(
    (session) => session.id === selection,
  )?.startsAt;
  useEffect(() => {
    if (selectedStart) setDay(day(selectedStart, e.timezone));
  }, [selectedStart, e.timezone, selection]);
  const days = timetableDays(e.startsAt, e.endsAt, e.timezone);
  const activeDay = days.includes(selectedDay) ? selectedDay : days[0]!;
  const dayIndex = days.indexOf(activeDay);
  const now = meta.data?.now ?? e.startsAt;
  const today = day(now, e.timezone);
  const clock = meta.data ? Date.parse(now) : Number.NaN;
  const [midnight, nextMidnight] = dayBounds(activeDay, e.timezone);
  const sessions = scheduledSessions.flatMap((s) => {
    if (
      !s.startsAt ||
      !s.endsAt ||
      (roomId && s.roomId !== roomId)
    )
      return [];
    const clipped = clipSession(
      s.startsAt,
      s.endsAt,
      Math.max(midnight, Date.parse(e.startsAt)),
      Math.min(nextMidnight, Date.parse(e.endsAt)),
    );
    return clipped ? [{ ...s, ...clipped }] : [];
  });
  const roomRows = eventRooms.filter((r) => !roomId || r.id === roomId);
  const draft = data.sessions.filter((x) => x.status === "DRAFT");
  const hour = 3600000,
    scale = 90;
  const firstHour = Math.min(
    8,
    ...sessions.map((x) => Math.floor((x.from - midnight) / hour)),
  );
  const endHour = Math.min(
    (nextMidnight - midnight) / hour,
    Math.max(17, ...sessions.map((x) => Math.ceil((x.to - midnight) / hour))),
  );
  return (
    <>
      <div className="section-heading">
        <div>
          <h2>Sessions & schedule</h2>
          <p className="muted small">Programme timetable</p>
        </div>
        <Link className="button primary" to={root + "/new"}>
          <Plus size={17} />
          Add session
        </Link>
      </div>
      <div className="schedule-toolbar">
        <div className="filters">
          <button
            className="icon-button"
            aria-label="Previous schedule day"
            disabled={dayIndex <= 0}
            onClick={() => setDay(days[dayIndex - 1]!)}
          >
            <ChevronLeft size={18} />
          </button>
          <button
            className="button secondary small-button"
            disabled={!days.includes(today)}
            onClick={() => setDay(today)}
          >
            Today
          </button>
          <button
            className="icon-button"
            aria-label="Next schedule day"
            disabled={dayIndex >= days.length - 1}
            onClick={() => setDay(days[dayIndex + 1]!)}
          >
            <ChevronRight size={18} />
          </button>
          <select
            aria-label="Schedule day"
            value={activeDay}
            onChange={(x) => setDay(x.target.value)}
          >
            {days.map((d) => (
              <option key={d} value={d}>
                {date(d + "T12:00:00Z", "UTC")}
                {d === today ? " · Today" : ""}
              </option>
            ))}
          </select>
          <select
            aria-label="Schedule room"
            value={roomId}
            disabled={!eventRooms.length}
            onChange={(x) => setRoom(x.target.value)}
          >
            <option value="">All rooms</option>
            {eventRooms.map((r) => (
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
            <Agenda
              data={data}
              onSelect={(id) => navigate(root + "/" + id)}
              dayFilter={activeDay}
              roomFilter={roomId}
            />
          ) : !roomRows.length ? (
            <Empty title="No scheduled sessions">
              <Link className="button secondary" to={root + "/new"}>
                Add a session
              </Link>
            </Empty>
          ) : (
            <>
              <p className="schedule-zone">
                {e.timezone}
                {activeDay === today ? " · Today" : ""} · Select a session to
                edit
              </p>
              <div
                className="timetable-scroll"
                tabIndex={0}
                role="region"
                aria-label="Room timetable"
              >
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
                      {Array.from(
                        { length: Math.ceil(endHour - firstHour) },
                        (_, i) => (
                          <span key={i} style={{ top: i * scale }}>
                            {time(
                              new Date(
                                midnight + (firstHour + i) * hour,
                              ).toISOString(),
                              e.timezone,
                            )}
                          </span>
                        ),
                      )}
                    </div>
                    {roomRows.map((r) => (
                      <div
                        className="room-track"
                        key={r.id}
                        style={{ backgroundSize: "100% " + scale + "px" }}
                      >
                        {clock >= midnight + firstHour * hour &&
                          clock < midnight + endHour * hour && (
                            <div
                              className="calendar-now"
                              aria-label="Current time"
                              style={{
                                top:
                                  ((clock - midnight) / hour - firstHour) *
                                  scale,
                              }}
                            />
                          )}
                        {overlapLanes(
                          sessions.filter((x) => x.roomId === r.id),
                        ).map((x) => (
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
                                ((x.from - midnight) / hour - firstHour) *
                                scale,
                              height: ((x.to - x.from) / hour) * scale,
                              minHeight: 0,
                              left:
                                "calc(5px + (100% - 10px) * " +
                                x.lane / x.lanes +
                                ")",
                              width:
                                "calc((100% - 10px) / " + x.lanes + " - 3px)",
                              overflow: "hidden",
                            }}
                            aria-pressed={selection === x.id}
                            title={x.title}
                            onClick={() => navigate(root + "/" + x.id)}
                          >
                            <span className="block-time">
                              {time(new Date(x.from).toISOString(), e.timezone)}
                              –{time(new Date(x.to).toISOString(), e.timezone)}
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
                  {roomId ? (
                    <button
                      className="button secondary"
                      onClick={() => setRoom("")}
                    >
                      Show all rooms
                    </button>
                  ) : (
                    <Link className="button secondary" to={root + "/new"}>
                      Add a session
                    </Link>
                  )}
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
