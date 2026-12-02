import { useLocation } from "react-router-dom";
import { useEffect, useState } from "react";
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
  dayFilter,
  roomFilter,
}: {
  data: EventData;
  attendee?: boolean;
  onSelect?: (id: string) => void;
  dayFilter?: string;
  roomFilter?: string;
}) {
  const { hash } = useLocation();
  const focusSession = data.sessions.find((s) => hash === "#session-" + s.id);
  const zone = data.event.timezone,
    days = [
      ...new Set(
        data.sessions
          .filter((x) => x.startsAt && x.endsAt)
          .flatMap((x) => timetableDays(x.startsAt!, x.endsAt!, zone)),
      ),
    ].sort();
  const [selected, setSelected] = useState(
      focusSession?.startsAt
        ? day(focusSession.startsAt, zone)
        : (days[0] ?? day(data.event.startsAt, zone)),
    ),
    [room, setRoom] = useState("");
  useEffect(() => {
    if (focusSession?.startsAt) setSelected(day(focusSession.startsAt, zone));
  }, [focusSession?.startsAt, zone]);
  useEffect(() => {
    if (hash.startsWith("#session-")) {
      const target = document.getElementById(hash.slice(1));
      target?.scrollIntoView({ block: "center" });
      target?.focus({ preventScroll: true });
    }
  }, [hash, selected]);
  const [from, to] = dayBounds(dayFilter ?? selected, zone);
  const sessions = data.sessions
    .filter(
      (x) =>
        x.status !== "DRAFT" &&
        x.startsAt &&
        x.endsAt &&
        clipSession(x.startsAt, x.endsAt, from, to) &&
        (!(roomFilter ?? room) || x.roomId === (roomFilter ?? room)),
    )
    .sort(
      (a, b) =>
        a.startsAt!.localeCompare(b.startsAt!) || a.id.localeCompare(b.id),
    );
  return (
    <>
      {!dayFilter && (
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
              <option value={selected}>
                {date(data.event.startsAt, zone)}
              </option>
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
      )}
      <div className="agenda-list">
        {sessions.map((x) => (
          <article
            id={"session-" + x.id}
            tabIndex={-1}
            data-linked-record={
              hash === "#session-" + x.id ? "true" : undefined
            }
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
                  value={
                    x.status === "CANCELLED"
                      ? "CANCELLED"
                      : x.mode === "OPEN"
                        ? "Open access"
                        : "Reservation required"
                  }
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
              {attendee && (
                <SessionActions
                  session={x}
                  event={data.event}
                  confirmed={data.counts[x.id]}
                />
              )}
            </div>
          </article>
        ))}
      </div>
      {!sessions.length && <Empty title="No sessions on this day" />}
    </>
  );
}
