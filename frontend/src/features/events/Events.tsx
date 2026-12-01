import { useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { CalendarDays, Clock3, MapPin, Plus, Users } from "lucide-react";
import { useRead, useAction, useApp } from "../../app/state";
import {
  eventTypes,
  type Event,
  type EventInput,
} from "../../api/contracts/types";
import {
  Empty,
  ErrorMessage,
  Field,
  PageTitle,
  Pagination,
  QueryState,
  Save,
  SearchField,
  Status,
} from "../../shared/ui";
import {
  date,
  defaultZone,
  localInput,
  pretty,
  time,
  toInstant,
} from "../../shared/time";
import { Agenda } from "../schedule/Agenda";
import { EventParticipation } from "../participation/Actions";
export function EventList({
  audience,
}: {
  audience: "public" | "owner" | "staff";
}) {
  const q = useRead(
    audience === "owner"
      ? "owned"
      : audience === "staff"
        ? "assigned"
        : "events",
  );
  const [search, setSearch] = useState(""),
    [filter, setFilter] = useState(""),
    [page, setPage] = useState(0);
  const rows =
    q.data?.filter(
      ({ event }) =>
        event.title.toLowerCase().includes(search.toLowerCase()) &&
        (!filter || event.status === filter || event.type === filter),
    ) ?? [];
  return (
    <>
      <PageTitle
        eyebrow={
          audience === "public"
            ? "Meet. Learn. Connect."
            : audience === "owner"
              ? "Organizer workspace"
              : "Event operations"
        }
        title={
          audience === "public"
            ? "Find your next idea."
            : audience === "owner"
              ? "Your events"
              : "Assigned events"
        }
        description={
          audience === "public"
            ? "Conversations worth having. People worth meeting."
            : audience === "owner"
              ? "Plan the details. Make room for what matters."
              : "Choose an event to open the check-in desk."
        }
      >
        {audience === "owner" && (
          <Link className="button primary" to="/organizer/events/new">
            <Plus size={18} />
            Create event
          </Link>
        )}
      </PageTitle>
      {audience === "public" && (
        <section className="discovery-banner">
          <div>
            <p className="eyebrow">Happening in our community</p>
            <h2>
              A shared space.
              <br />A fresh perspective.
            </h2>
            <p>Explore the programme. Reserve your place.</p>
          </div>
          <div className="banner-art" aria-hidden="true">
            <div />
            <div />
            <div />
            <div />
          </div>
        </section>
      )}
      <div className="filters event-filters">
        <SearchField
          value={search}
          onChange={(s) => {
            setSearch(s);
            setPage(0);
          }}
          placeholder="Search events"
        />
        <select
          aria-label="Filter events"
          value={filter}
          onChange={(e) => {
            setFilter(e.target.value);
            setPage(0);
          }}
        >
          <option value="">
            All {audience === "public" ? "types" : "statuses"}
          </option>
          {(audience === "public"
            ? eventTypes
            : ["DRAFT", "PUBLISHED", "ONGOING", "COMPLETED", "CANCELLED"]
          ).map((x) => (
            <option key={x} value={x}>
              {pretty(x)}
            </option>
          ))}
        </select>
        <span className="result-count">{rows.length} events</span>
      </div>
      <QueryState pending={q.isPending} error={q.error} retry={q.refetch}>
        <div
          className={
            "event-grid " + (audience === "public" ? "" : "management-grid")
          }
        >
          {rows
            .slice(page * 9, page * 9 + 9)
            .map(({ event: e, venues, confirmed }) => (
              <Link
                className="event-card"
                key={e.id}
                to={
                  audience === "owner"
                    ? "/organizer/events/" + e.id
                    : audience === "staff"
                      ? "/staff/events/" + e.id
                      : "/events/" + e.id
                }
              >
                <div className={"event-card-top theme-" + e.type.toLowerCase()}>
                  <span className="event-type">{pretty(e.type)}</span>
                  <Status value={e.status} />
                  <div className="event-card-graphic" aria-hidden="true">
                    <span />
                    <span />
                    <span />
                  </div>
                </div>
                <div className="event-card-body">
                  <p className="event-date">
                    {date(e.startsAt, e.timezone)} ·{" "}
                    {time(e.startsAt, e.timezone)}
                  </p>
                  <h2>{e.title}</h2>
                  <p className="location-line">
                    <MapPin size={15} />
                    {venues.length ? venues.join(" + ") : "No rooms scheduled"}
                  </p>
                  <div className="event-card-footer">
                    <span>
                      <Users size={15} />
                      {audience === "owner"
                        ? `${confirmed} / ${e.capacity} registered`
                        : "Free registration"}
                    </span>
                    <span className="text-link">Open event</span>
                  </div>
                </div>
              </Link>
            ))}
        </div>
        {!rows.length && (
          <Empty
            title={
              audience === "staff" ? "No assigned events" : "No matching events"
            }
          >
            {search || filter ? (
              <button
                className="button secondary"
                onClick={() => {
                  setSearch("");
                  setFilter("");
                }}
              >
                Clear filters
              </button>
            ) : audience === "owner" ? (
              <Link to="/organizer/events/new">Create your first event</Link>
            ) : (
              <p className="muted">
                {audience === "staff"
                  ? "Your organizer can assign you from an event’s Staff tab."
                  : "Published events will appear here."}
              </p>
            )}
          </Empty>
        )}
        <Pagination total={rows.length} page={page} onPage={setPage} size={9} />
      </QueryState>
    </>
  );
}
export function EventEditor() {
  const { eid } = useParams(),
    q = useRead("workspace", { id: eid }, !!eid),
    meta = useRead("meta");
  return (
    <>
      <PageTitle
        eyebrow="Organizer workspace"
        title={eid ? "Edit event" : "Create an event"}
      />
      <QueryState
        pending={!!eid && q.isPending}
        error={eid ? q.error : null}
        retry={q.refetch}
      >
        {meta.data && (
          <EventForm
            key={eid ?? "new"}
            event={q.data?.event}
            now={meta.data.now}
          />
        )}
      </QueryState>
    </>
  );
}
function EventForm({ event, now }: { event?: Event; now: string }) {
  const zone = event?.timezone ?? defaultZone,
    navigate = useNavigate(),
    action = useAction("saveEvent", event ? "Event updated" : "Draft created");
  const future = new Date(Date.parse(now) + 5 * 86400000).toISOString();
  const [data, setData] = useState<EventInput>(
    event ?? {
      title: "",
      description: "",
      type: "CONFERENCE",
      timezone: zone,
      capacity: 100,
      startsAt: future,
      endsAt: new Date(Date.parse(future) + 6 * 3600000).toISOString(),
      registrationOpensAt: now,
      registrationClosesAt: new Date(
        Date.parse(future) - 3600000,
      ).toISOString(),
      cancellationDeadline: new Date(
        Date.parse(future) - 1800000,
      ).toISOString(),
    },
  );
  const [times, setTimes] = useState({
    startsAt: localInput(data.startsAt, zone),
    endsAt: localInput(data.endsAt, zone),
    registrationOpensAt: localInput(data.registrationOpensAt, zone),
    registrationClosesAt: localInput(data.registrationClosesAt, zone),
    cancellationDeadline: localInput(data.cancellationDeadline, zone),
  });
  const [error, setError] = useState<unknown>(null);
  function dateField(key: keyof typeof times, label: string, frozen = false) {
    return (
      <Field label={label}>
        <input
          type="datetime-local"
          required
          disabled={frozen}
          value={times[key]}
          onChange={(e) => setTimes({ ...times, [key]: e.target.value })}
        />
      </Field>
    );
  }
  return (
    <form
      className="surface event-form"
      onSubmit={async (e) => {
        e.preventDefault();
        setError(null);
        try {
          const converted = Object.fromEntries(
            Object.entries(times).map(([key, value]) => [
              key,
              toInstant(value, data.timezone),
            ]),
          ) as typeof times;
          const result = await action.run({
            id: event?.id,
            data: { ...data, ...converted },
          });
          if (result) navigate("/organizer/events/" + result.id);
        } catch (err) {
          setError(err);
        }
      }}
    >
      <ErrorMessage error={error ?? action.error} />
      <h2>Event details</h2>
      <Field label="Event title">
        <input
          required
          maxLength={160}
          value={data.title}
          onChange={(e) => setData({ ...data, title: e.target.value })}
        />
      </Field>
      <Field label="Description">
        <textarea
          rows={3}
          value={data.description}
          onChange={(e) => setData({ ...data, description: e.target.value })}
        />
      </Field>
      <div className="form-grid">
        <Field label="Event type">
          <select
            value={data.type}
            onChange={(e) =>
              setData({ ...data, type: e.target.value as EventInput["type"] })
            }
          >
            {eventTypes.map((t) => (
              <option key={t} value={t}>
                {pretty(t)}
              </option>
            ))}
          </select>
        </Field>
        <Field label="Event capacity">
          <input
            type="number"
            min={1}
            step={1}
            required
            value={data.capacity}
            onChange={(e) =>
              setData({ ...data, capacity: e.target.valueAsNumber })
            }
          />
        </Field>
      </div>
      <h2>Dates & timezone</h2>
      <Field
        label="IANA timezone"
        hint="All times below are local to this event."
      >
        <input
          value={data.timezone}
          required
          disabled={!!event?.publishedAt}
          onChange={(e) => setData({ ...data, timezone: e.target.value })}
          list="timezones"
        />
        <datalist id="timezones">
          <option>Asia/Ho_Chi_Minh</option>
          <option>Asia/Bangkok</option>
          <option>Europe/London</option>
          <option>America/New_York</option>
          <option>UTC</option>
        </datalist>
      </Field>
      <div className="form-grid">
        {dateField("startsAt", "Event start", !!event?.publishedAt)}
        {dateField("endsAt", "Event end", !!event?.publishedAt)}
      </div>
      <h2>Registration window</h2>
      <div className="form-grid">
        {dateField("registrationOpensAt", "Registration opens")}
        {dateField("registrationClosesAt", "Registration closes")}
        {dateField("cancellationDeadline", "Cancellation deadline")}
      </div>
      <div className="form-actions">
        <Link
          className="button secondary"
          to={event ? "/organizer/events/" + event.id : "/organizer/events"}
        >
          Cancel
        </Link>
        <Save
          pending={action.isPending}
          label={event ? "Save event" : "Create draft"}
        />
      </div>
    </form>
  );
}
export function EventDetail() {
  const { eid } = useParams(),
    q = useRead("event", { id: eid }),
    { user } = useApp();
  return (
    <QueryState pending={q.isPending} error={q.error} retry={q.refetch}>
      {q.data && (
        <>
          <Link className="breadcrumb" to="/events">
            Explore events
          </Link>
          <div className="event-detail-heading">
            <p className="eyebrow">
              {pretty(q.data.event.type)} ·{" "}
              <Status value={q.data.event.status} />
            </p>
            <h1>{q.data.event.title}</h1>
            <p className="description">{q.data.event.description}</p>
            <div className="event-facts">
              <span>
                <CalendarDays size={18} />
                {date(q.data.event.startsAt, q.data.event.timezone)}
              </span>
              <span>
                <Clock3 size={18} />
                {time(q.data.event.startsAt, q.data.event.timezone)}–
                {time(q.data.event.endsAt, q.data.event.timezone)}
              </span>
              <span>
                <MapPin size={18} />
                {q.data.venues.map((x) => x.name).join(" + ") ||
                  "No rooms scheduled"}
              </span>
            </div>
            <small className="muted">{q.data.event.timezone}</small>
          </div>
          {user?.role === "ATTENDEE" ? (
            <EventParticipation event={q.data.event} />
          ) : !user ? (
            <div className="registration-strip">
              <span>Free registration · Sign in to reserve your place</span>
              <Link
                className="button primary"
                to={"/login?next=/events/" + eid}
              >
                Sign in
              </Link>
            </div>
          ) : (
            <div className="notice-inline">
              Attendee accounts can register for this event.
            </div>
          )}
          <div className="section-heading">
            <h2>Event programme</h2>
            <span className="muted">{q.data.sessions.length} sessions</span>
          </div>
          <Agenda data={q.data} attendee={user?.role === "ATTENDEE"} />
        </>
      )}
    </QueryState>
  );
}
