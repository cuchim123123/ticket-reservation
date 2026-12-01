import { useState, type CSSProperties } from "react";
import { Link } from "react-router-dom";
import { Temporal } from "@js-temporal/polyfill";
import { CalendarDays, ChevronLeft, ChevronRight, Plus } from "lucide-react";
import {
  clipSession,
  day,
  dayBounds,
  defaultZone,
  time,
  date,
} from "../../shared/time";
import { Modal, Status } from "../../shared/ui";
import { overlapLanes } from "./layout";

export type CalendarItem = {
  id: string;
  group: string;
  title: string;
  status: string;
  startsAt: string;
  endsAt: string;
  zone: string;
  kind: "event" | "session" | "reserved" | "bookmark";
  location?: string;
  href: string;
};
type View = "month" | "week" | "day";
const hour = 3600000;
const weekdays = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];
const colors = ["fern", "blue", "violet", "amber", "teal"];
function color(group: string) {
  let hash = 0;
  for (const char of group) hash = (hash * 31 + char.charCodeAt(0)) >>> 0;
  return colors[hash % colors.length];
}

export function useCalendar(now: string) {
  const today = day(now, defaultZone);
  const [dateKey, setDate] = useState(today),
    [view, setView] = useState<View>("month");
  const focus = Temporal.PlainDate.from(dateKey);
  const first = view === "month" ? focus.with({ day: 1 }) : focus;
  const start =
    view === "day" ? first : first.subtract({ days: first.dayOfWeek - 1 });
  const days = Array.from(
    { length: view === "month" ? 42 : view === "week" ? 7 : 1 },
    (_, i) => start.add({ days: i }).toString(),
  );
  const from = new Date(dayBounds(days[0]!, defaultZone)[0]).toISOString();
  const to = new Date(dayBounds(days.at(-1)!, defaultZone)[1]).toISOString();
  function move(direction: number) {
    setDate(
      focus
        .add(
          view === "month"
            ? { months: direction }
            : view === "week"
              ? { weeks: direction }
              : { days: direction },
        )
        .toString(),
    );
  }
  return {
    today,
    dateKey,
    view,
    setView,
    setDate,
    focus,
    days,
    from,
    to,
    move,
    now,
  };
}
type CalendarState = ReturnType<typeof useCalendar>;

function CalendarItemButton({
  item,
  onSelect,
  style,
  extra = "",
}: {
  item: CalendarItem;
  onSelect: () => void;
  style?: CSSProperties;
  extra?: string;
}) {
  return (
    <button
      type="button"
      className={
        "calendar-entry " + color(item.group) + " " + item.kind + " " + extra
      }
      style={style}
      onClick={onSelect}
      aria-label={item.title + ", " + item.kind}
    >
      <span>{item.title}</span>
      <small>
        {item.kind === "bookmark"
          ? "Bookmarked"
          : item.kind === "reserved"
            ? "Reserved"
            : item.kind === "session"
              ? "Session"
              : "Event"}
      </small>
    </button>
  );
}

export function CalendarBoard({
  calendar,
  items,
  loading = false,
  onCreate,
}: {
  calendar: CalendarState;
  items: CalendarItem[];
  loading?: boolean;
  onCreate?: (slot: string) => void;
}) {
  const { view, today, days, focus, dateKey, now } = calendar;
  const [selected, setSelected] = useState<CalendarItem>();
  const isMonth = view === "month";
  const heading = focus.toLocaleString(
    "en-GB",
    isMonth
      ? { month: "long", year: "numeric" }
      : { day: "numeric", month: "long", year: "numeric" },
  );
  const annotations = items.filter(
    (item) => item.startsAt < calendar.to && item.endsAt > calendar.from,
  );
  function openDate(dateKey: string) {
    calendar.setDate(dateKey);
    calendar.setView("day");
  }
  const defaultSlot = Temporal.PlainDate.from(dateKey)
    .toPlainDateTime({ hour: 9 })
    .toZonedDateTime(defaultZone)
    .toInstant();
  const plannedSlot =
    defaultSlot.epochMilliseconds > Date.parse(now)
      ? defaultSlot
      : Temporal.Instant.from(now).add({ hours: 1 });
  return (
    <section className="planning-calendar" aria-label="Calendar">
      <div className="calendar-toolbar">
        <div className="calendar-nav">
          <button
            className="icon-button"
            aria-label="Previous period"
            onClick={() => calendar.move(-1)}
          >
            <ChevronLeft size={18} />
          </button>
          <button
            className="button secondary small-button"
            onClick={() => calendar.setDate(today)}
          >
            Today
          </button>
          <button
            className="icon-button"
            aria-label="Next period"
            onClick={() => calendar.move(1)}
          >
            <ChevronRight size={18} />
          </button>
        </div>
        <h2 aria-live="polite">{heading}</h2>
        <div className="calendar-nav">
          <input
            type="date"
            aria-label="Calendar date"
            value={dateKey}
            onChange={(e) => {
              if (e.target.value) calendar.setDate(e.target.value);
            }}
          />
          <select
            aria-label="Calendar view"
            value={view}
            onChange={(e) => calendar.setView(e.target.value as View)}
          >
            <option value="month">Month</option>
            <option value="week">Week</option>
            <option value="day">Day</option>
          </select>
          {onCreate && (
            <button
              className="button primary small-button"
              disabled={dateKey < today}
              onClick={() => onCreate(plannedSlot.toString())}
            >
              <Plus size={16} /> Create event
            </button>
          )}
        </div>
      </div>
      <div className="calendar-zone">
        <CalendarDays size={15} />
        {defaultZone}
        {loading && <span role="status">Loading calendar…</span>}
      </div>
      {!loading && annotations.length === 0 && (
        <p className="calendar-empty">No items in this view.</p>
      )}
      <div
        className="calendar-scroll"
        tabIndex={0}
        role="region"
        aria-label={view + " calendar grid"}
      >
        {isMonth ? (
          <div className="calendar-month">
            {weekdays.map((name) => (
              <div key={name} className="calendar-weekday">
                {name}
              </div>
            ))}
            {days.map((key) => {
              const [start, end] = dayBounds(key, defaultZone);
              const visible = annotations.filter((x) =>
                clipSession(x.startsAt, x.endsAt, start, end),
              );
              return (
                <div
                  key={key}
                  className={
                    "calendar-date-cell" +
                    (key === today ? " today" : "") +
                    (key.slice(0, 7) !== dateKey.slice(0, 7) ? " outside" : "")
                  }
                >
                  <button
                    className="calendar-day-number"
                    aria-current={key === today ? "date" : undefined}
                    aria-label={date(key + "T12:00:00Z", "UTC")}
                    onClick={() => openDate(key)}
                  >
                    {Number(key.slice(-2))}
                  </button>
                  {visible.slice(0, 3).map((item) => (
                    <CalendarItemButton
                      key={item.id}
                      item={item}
                      onSelect={() => setSelected(item)}
                      extra={
                        Date.parse(item.startsAt) < start ? "continued" : ""
                      }
                    />
                  ))}
                  {visible.length > 3 && (
                    <button
                      className="button secondary small-button"
                      onClick={() => openDate(key)}
                    >
                      +{visible.length - 3} more
                    </button>
                  )}
                </div>
              );
            })}
          </div>
        ) : (
          <div
            className={"calendar-timeline " + view}
            style={{
              gridTemplateColumns:
                "repeat(" +
                days.length +
                ",minmax(" +
                (view === "week" ? 150 : 270) +
                "px,1fr))",
            }}
          >
            {days.map((key) => {
              const [start, end] = dayBounds(key, defaultZone);
              const clipped = annotations.flatMap((item) => {
                const span = clipSession(
                  item.startsAt,
                  item.endsAt,
                  start,
                  end,
                );
                return span ? [{ ...item, ...span }] : [];
              });
              const first = Math.min(
                8,
                ...clipped.map((item) =>
                  Math.floor((item.from - start) / hour),
                ),
              );
              const last = Math.min(
                (end - start) / hour,
                Math.max(
                  19,
                  ...clipped.map((item) => Math.ceil((item.to - start) / hour)),
                ),
              );
              const px = 56,
                clock = Date.parse(now);
              return (
                <div
                  className={
                    "calendar-column" + (key === today ? " today" : "")
                  }
                  key={key}
                >
                  <button
                    className="calendar-day-number"
                    onClick={() => openDate(key)}
                    aria-current={key === today ? "date" : undefined}
                  >
                    {date(key + "T12:00:00Z", "UTC")}
                  </button>
                  <div
                    className="calendar-time-track"
                    style={{ height: (last - first) * px }}
                  >
                    {Array.from({ length: Math.ceil(last - first) }, (_, i) => {
                      const slot = start + (first + i) * hour,
                        iso = new Date(slot).toISOString();
                      return (
                        <div
                          className="calendar-hour"
                          style={{ top: i * px, height: px }}
                          key={slot}
                        >
                          {onCreate && slot > clock ? (
                            <button
                              title="Create event"
                              aria-label={
                                "Create event " + date(iso) + " " + time(iso)
                              }
                              onClick={() => onCreate(iso)}
                            >
                              {time(iso)} <Plus size={12} />
                            </button>
                          ) : (
                            <span>{time(iso)}</span>
                          )}
                        </div>
                      );
                    })}
                    {overlapLanes(clipped).map((item) => (
                      <CalendarItemButton
                        key={item.id}
                        item={item}
                        onSelect={() => setSelected(item)}
                        style={{
                          top: ((item.from - start) / hour - first) * px,
                          height: ((item.to - item.from) / hour) * px,
                          left:
                            "calc(45px + (100% - 48px) * " +
                            item.lane / item.lanes +
                            ")",
                          width:
                            "calc((100% - 48px) / " + item.lanes + " - 2px)",
                        }}
                      />
                    ))}
                    {clock >= start + first * hour &&
                      clock < start + last * hour && (
                        <div
                          className="calendar-now"
                          style={{ top: ((clock - start) / hour - first) * px }}
                          aria-label="Current time"
                        />
                      )}
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
      {selected && (
        <Modal title={selected.title} close={() => setSelected(undefined)}>
          <Status value={selected.status} />
          <p>
            {date(selected.startsAt, selected.zone)} ·{" "}
            {time(selected.startsAt, selected.zone)} –{" "}
            {date(selected.endsAt, selected.zone)} ·{" "}
            {time(selected.endsAt, selected.zone)} ({selected.zone})
          </p>
          {selected.location && <p>{selected.location}</p>}
          <div className="form-actions">
            <Link
              className="button primary"
              to={selected.href}
              onClick={() => setSelected(undefined)}
            >
              Open {selected.kind === "event" ? "event" : "session"}
            </Link>
          </div>
        </Modal>
      )}
    </section>
  );
}
