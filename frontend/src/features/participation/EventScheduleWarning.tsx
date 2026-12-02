import type { EventScheduleConflict, MyData } from "../../api/contracts/types";
import { date, overlap, time } from "../../shared/time";

export function confirmedEvents(data: MyData) {
  const eventIds = new Set(
    data.registrations
      .filter((r) => r.status === "CONFIRMED")
      .map((r) => r.eventId),
  );
  return data.events.filter(
    (e) => e.status !== "CANCELLED" && eventIds.has(e.id),
  );
}

export function overlappingEvents(
  event: EventScheduleConflict,
  events: EventScheduleConflict[],
) {
  return events.filter(
    (other) =>
      other.id !== event.id &&
      overlap(event.startsAt, event.endsAt, other.startsAt, other.endsAt),
  );
}

export function EventScheduleWarning({
  event,
  conflicts,
}: {
  event: EventScheduleConflict;
  conflicts: EventScheduleConflict[];
}) {
  if (!conflicts.length) return null;
  return (
    <div className="warning" role="status">
      <strong>Overlapping event registrations</strong>
      <ul>
        {[event, ...conflicts].map(({ id, title, startsAt, endsAt, timezone }) => (
          <li key={id}>
            {title} · {date(startsAt, timezone)} {time(startsAt, timezone)} to{" "}
            {date(endsAt, timezone)} {time(endsAt, timezone)} ({timezone})
          </li>
        ))}
      </ul>
    </div>
  );
}
