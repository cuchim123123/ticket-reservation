import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { useRead } from "../../app/state";
import { PageTitle, ErrorMessage, Field } from "../../shared/ui";
import { pretty } from "../../shared/time";
import { CalendarBoard, useCalendar, type CalendarItem } from "./Calendar";

export function OrganizerCalendarPage() {
  const meta = useRead("meta");
  return meta.data && <OrganizerCalendar now={meta.data.now} />;
}
function OrganizerCalendar({ now }: { now: string }) {
  const calendar = useCalendar(now);
  const q = useRead("organizerCalendar", {
    from: calendar.from,
    to: calendar.to,
  });
  const navigate = useNavigate();
  const [event, setEvent] = useState(""),
    [status, setStatus] = useState(""),
    [venue, setVenue] = useState(""),
    [room, setRoom] = useState(""),
    [events, setEvents] = useState(true),
    [sessions, setSessions] = useState(true);
  const rows = q.data?.entries ?? [];
  const byEvent = new Map(rows.map((x) => [x.eventId, x.eventTitle]));
  const venues = [
    ...new Set(rows.flatMap((x) => x.venue?.split(" · ") ?? [])),
  ].sort();
  const rooms = [
    ...new Set(rows.flatMap((x) => (x.room ? [x.room] : []))),
  ].sort();
  const statuses = [...new Set(rows.map((x) => x.status))].sort();
  const roomEvents = new Set(
    rows.filter((x) => x.room === room).map((x) => x.eventId),
  );
  const items: CalendarItem[] = rows
    .filter(
      (x) =>
        (x.sessionId ? sessions : events) &&
        (!event || x.eventId === event) &&
        (!status || x.status === status) &&
        (!venue || x.venue?.split(" · ").includes(venue)) &&
        (!room || (x.sessionId ? x.room === room : roomEvents.has(x.eventId))),
    )
    .map((x) => ({
      id: x.sessionId ?? x.eventId,
      group: x.eventId,
      title: x.title,
      status: x.status,
      startsAt: x.startsAt,
      endsAt: x.endsAt,
      kind: x.sessionId ? "session" : "event",
      zone: x.timezone,
      location: [x.venue, x.room].filter(Boolean).join(" · "),
      href:
        "/organizer/events/" +
        x.eventId +
        (x.sessionId ? "/schedule/" + x.sessionId : ""),
    }));
  return (
    <>
      <PageTitle
        title="Planning calendar"
        eyebrow="Organizer workspace"
        description="Your owned events and their sessions. Resource availability is checked when scheduling."
      />
      <div className="filters planning-filters">
        <label className="check">
          <input
            type="checkbox"
            checked={events}
            onChange={(e) => setEvents(e.target.checked)}
          />{" "}
          Events
        </label>
        <label className="check">
          <input
            type="checkbox"
            checked={sessions}
            onChange={(e) => setSessions(e.target.checked)}
          />{" "}
          Sessions
        </label>
        <Field label="Event">
          <select value={event} onChange={(e) => setEvent(e.target.value)}>
            <option value="">All events</option>
            {event && !byEvent.has(event) && (
              <option value={event}>Previously selected event</option>
            )}
            {[...byEvent].map(([id, title]) => (
              <option key={id} value={id}>
                {title}
              </option>
            ))}
          </select>
        </Field>
        <CalendarFilter
          label="Status"
          value={status}
          values={statuses}
          update={setStatus}
          format={pretty}
        />
        <CalendarFilter
          label="Venue"
          value={venue}
          values={venues}
          update={setVenue}
        />
        <CalendarFilter
          label="Room"
          value={room}
          values={rooms}
          update={setRoom}
        />
      </div>
      <ErrorMessage error={q.error} />
      <CalendarBoard
        calendar={calendar}
        items={items}
        loading={q.isPending}
        onCreate={(slot) =>
          navigate("/organizer/events/new?" + new URLSearchParams({ slot }))
        }
      />
    </>
  );
}
function CalendarFilter({
  label,
  value,
  values,
  update,
  format = (x: string) => x,
}: {
  label: string;
  value: string;
  values: string[];
  update: (x: string) => void;
  format?: (x: string) => string;
}) {
  return (
    <Field label={label}>
      <select value={value} onChange={(e) => update(e.target.value)}>
        <option value="">Any {label.toLowerCase()}</option>
        {value && !values.includes(value) && (
          <option value={value}>{format(value)}</option>
        )}
        {values.map((x) => (
          <option key={x} value={x}>
            {format(x)}
          </option>
        ))}
      </select>
    </Field>
  );
}
