import { useState } from "react";
import { Clock3, MapPin, Mic2 } from "lucide-react";
import type { EventData, Session } from "../../api/contracts/types";
import {
  day,
  date,
  time,
  timetableDays,
  dayBounds,
  clipSession,
} from "../../shared/time";
import { Empty, Status } from "../../shared/ui";
import { SessionActions } from "../participation/Actions";
export function SessionInfo({
  session,
  data,
}: {
  session: Session;
  data: EventData;
}) {
  const room = data.rooms.find((r) => r.id === session.roomId),
    venue = data.venues.find((v) => v.id === room?.venueId);
  return (
    <>
      <span>
        <MapPin size={14} />
        {room?.name ?? "No room"}
        {venue ? " · " + venue.name : ""}
      </span>
      <span>
        <Mic2 size={14} />
        {session.speakerIds
          .map((id) => data.speakers.find((p) => p.id === id)?.name)
          .filter(Boolean)
          .join(", ") || "No speakers assigned"}
      </span>
    </>
  );
}
export function Agenda({
  data,
  attendee = false,
  onSelect,
}: {
  data: EventData;
  attendee?: boolean;
  onSelect?: (id: string) => void;
}) {
  const zone = data.event.timezone,
    days = [
      ...new Set(
        data.sessions
          .filter((x) => x.startsAt && x.endsAt)
          .flatMap((x) => timetableDays(x.startsAt!, x.endsAt!, zone)),
      ),
    ].sort();
  const [selected, setSelected] = useState(
      days[0] ?? day(data.event.startsAt, zone),
    ),
    [room, setRoom] = useState("");
  const [from, to] = dayBounds(selected, zone);
  const sessions = data.sessions
    .filter(
      (x) =>
        x.status !== "DRAFT" &&
        x.startsAt &&
        x.endsAt &&
        clipSession(x.startsAt, x.endsAt, from, to) &&
        (!room || x.roomId === room),
    )
    .sort(
      (a, b) =>
        a.startsAt!.localeCompare(b.startsAt!) || a.id.localeCompare(b.id),
    );
  return (
    <>
      <div className="filters agenda-filters">
        <select
          aria-label="Agenda day"
          value={selected}
          onChange={(e) => setSelected(e.target.value)}
        >
          {days.length ? (
            days.map((d) => (
              <option key={d} value={d}>
                {date(d + "T12:00:00Z", "UTC")}
              </option>
            ))
          ) : (
            <option value={selected}>{date(data.event.startsAt, zone)}</option>
          )}
        </select>
        <select
          aria-label="Agenda room"
          value={room}
          onChange={(e) => setRoom(e.target.value)}
        >
          <option value="">All rooms</option>
          {data.rooms.map((r) => (
            <option value={r.id} key={r.id}>
              {r.name}
            </option>
          ))}
        </select>
        <small>{zone}</small>
      </div>
      <div className="agenda-list">
        {sessions.map((x) => (
          <article
            className={
              "agenda-row " +
              (x.status === "CANCELLED" ? "cancelled-session" : "")
            }
            key={x.id}
          >
            <div className="agenda-time">
              <strong>
                {time(
                  new Date(
                    Math.max(from, Date.parse(x.startsAt!)),
                  ).toISOString(),
                  zone,
                )}
              </strong>
              <span>
                {time(
                  new Date(Math.min(to, Date.parse(x.endsAt!))).toISOString(),
                  zone,
                )}
              </span>
            </div>
            <div className="agenda-content">
              <div className="session-title-line">
                <h3>
                  {onSelect ? (
                    <button
                      className="text-button"
                      onClick={() => onSelect(x.id)}
                    >
                      {x.title}
                    </button>
                  ) : (
                    x.title
                  )}
                </h3>
                <Status
                  value={x.status === "CANCELLED" ? "CANCELLED" : x.mode}
                />
              </div>
              <p>{x.description}</p>
              <div className="session-meta">
                <SessionInfo session={x} data={data} />
                <span>
                  <Clock3 size={14} />
                  {x.mode === "OPEN"
                    ? "Open access · capacity " + x.capacity
                    : `${Math.max(0, x.capacity - (data.counts[x.id] ?? 0))} / ${x.capacity} places available`}
                </span>
              </div>
              {attendee && <SessionActions session={x} event={data.event} />}
            </div>
          </article>
        ))}
      </div>
      {!sessions.length && <Empty title="No sessions on this day" />}
    </>
  );
}
