import { useState } from "react";
import {
  Link,
  useNavigate,
  useLocation,
  useParams,
  useSearchParams,
} from "react-router-dom";
import { CalendarDays, Clock3, MapPin, Plus, Users } from "lucide-react";
import { useRead, useAction, useApp } from "../../app/state";
import {
  eventTypes,
  type Event,
  type EventInput,
} from "../../api/contracts/types";
import {
  BackLink,
  Empty,
  ErrorMessage,
  Field,
  PageTitle,
  Pagination,
  QueryState,
  Save,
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
import { CoverEditor, CoverPicker, EventCover } from "./EventCover";
import { useDebouncedSearch } from "../../shared/debounce";
import { DiscoveryFilters, defaultFilters } from "./DiscoveryFilters";
const EVENT_PAGE_SIZE = 9;

export function EventList({
  audience,
}: {
  audience: "public" | "subscribed" | "owner" | "staff";
}) {
  const [params, setParams] = useSearchParams();
  const location = useLocation();
  const { user } = useApp();
  const defaults = {
    ...defaultFilters,
    registration: audience === "public" ? "open" : "",
  };
  const filters = { ...defaults };
  for (const key of Object.keys(defaults) as (keyof typeof defaults)[])
    filters[key] = params.get(key) ?? defaults[key];
  const page = Math.max(0, Number.parseInt(params.get("page") ?? "0", 10) || 0);
  const search = useDebouncedSearch(filters.q.trim());
  const venue = useDebouncedSearch(filters.venue.trim());
  function setFilters(next: typeof filters) {
    const updated = new URLSearchParams();
    for (const key of Object.keys(defaults) as (keyof typeof defaults)[])
      if (next[key] !== defaults[key]) updated.set(key, next[key]);
    setParams(updated, { replace: true });
  }
  function setPage(next: number) {
    const updated = new URLSearchParams(params);
    if (next) updated.set("page", String(next));
    else updated.delete("page");
    setParams(updated, { replace: true });
  }
  const q = useRead("eventsPage", {
    audience,
    page,
    pageSize: EVENT_PAGE_SIZE,
    ...filters,
    q: search,
    venue,
    ...(audience === "staff"
      ? { phase: "", registration: "", venue: "", from: "", to: "", space: "" }
      : {}),
  });
  const rows = q.data?.items ?? [];
  return (
    <>
      <PageTitle
        eyebrow={
          audience === "public" || audience === "subscribed"
            ? undefined
            : audience === "owner"
              ? "Organizer workspace"
              : "Event operations"
        }
        title={
          audience === "subscribed"
            ? "Subscribed events"
            : audience === "public"
              ? "Explore events"
              : audience === "owner"
                ? "Your events"
                : "Assigned events"
        }
        description={
          audience === "public"
            ? undefined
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
      <DiscoveryFilters
        filters={filters}
        audience={audience}
        total={q.data?.total ?? 0}
        onChange={setFilters}
      />
      <QueryState pending={q.isPending} error={q.error} retry={q.refetch}>
        <div
          className={
            "event-grid " + (audience === "public" ? "" : "management-grid")
          }
        >
          {rows.map(({ event: e, venues, confirmed }) => (
            <article className="event-card" key={e.id}>
              <Link
                className="event-card-link"
                state={{ back: location.pathname + location.search }}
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
                  <EventCover event={e} className="card-cover" />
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
                        : confirmed >= e.capacity
                          ? "Full"
                          : e.capacity - confirmed + " places left"}
                    </span>
                    <span className="text-link">Open event</span>
                  </div>
                </div>
              </Link>
              {user?.role === "ATTENDEE" &&
                (audience === "public" || audience === "subscribed") && (
                  <div className="event-card-action">
                    <SubscriptionButton event={e} />
                  </div>
                )}
            </article>
          ))}
        </div>
        {!rows.length && (
          <Empty
            title={
              audience === "staff" ? "No assigned events" : "No matching events"
            }
          >
            {Object.entries(filters).some(
              ([key, value]) => key !== "sort" && !!value,
            ) ? (
              <button
                className="button secondary"
                onClick={() => {
                  setFilters(defaults);
                }}
              >
                Reset filters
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
        <Pagination
          total={q.data?.total ?? 0}
          page={page}
          onPage={setPage}
          size={EVENT_PAGE_SIZE}
        />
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
      <BackLink
        fallback={eid ? "/organizer/events/" + eid : "/organizer/events"}
      />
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
        {q.data &&
          ["DRAFT", "PUBLISHED", "ONGOING"].includes(q.data.event.status) &&
          (meta.data?.now ?? "") < q.data.event.endsAt && (
            <CoverEditor event={q.data.event} />
          )}
      </QueryState>
    </>
  );
}
function EventForm({ event, now }: { event?: Event; now: string }) {
  const zone = event?.timezone ?? defaultZone,
    navigate = useNavigate(),
    action = useAction("saveEvent", event ? "Event updated" : "Draft created"),
    upload = useAction("replaceCover", "");
  const [cover, setCover] = useState<File>(),
    [createdId, setCreatedId] = useState<string>();
  const [params] = useSearchParams();
  const prefill = params.get("slot");
  const slot =
    !event &&
    prefill &&
    Number.isFinite(Date.parse(prefill)) &&
    Date.parse(prefill) > Date.parse(now)
      ? new Date(prefill).toISOString()
      : null;
  const future = slot ?? new Date(Date.parse(now) + 5 * 86400000).toISOString();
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
        Math.max(
          Date.parse(future) - 3600000,
          (Date.parse(future) + Date.parse(now)) / 2,
        ),
      ).toISOString(),
      cancellationDeadline: new Date(
        Math.max(
          Date.parse(future) - 1800000,
          (Date.parse(future) * 3 + Date.parse(now)) / 4,
        ),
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
          const eventId = createdId ?? event?.id;
          const converted = Object.fromEntries(
            Object.entries(times).map(([key, value]) => [
              key,
              toInstant(value, data.timezone),
            ]),
          ) as typeof times;
          const result = createdId
            ? { id: createdId }
            : await action.run({
                id: eventId,
                data: { ...data, ...converted },
              });
          if (!result) return;
          if (!event && cover) {
            setCreatedId(result.id);
            if (
              (await upload.run({ eventId: result.id, image: cover })) !== null
            )
              return;
          }
          navigate("/organizer/events/" + result.id);
        } catch (err) {
          setError(err);
        }
      }}
    >
      <ErrorMessage error={error ?? upload.error ?? action.error} />
      {createdId && (
        <p role="status">
          Draft saved. Retry the cover upload or{" "}
          <Link to={"/organizer/events/" + createdId}>open the draft</Link>.
        </p>
      )}
      <fieldset className="event-fields" disabled={!!createdId}>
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
      </fieldset>
      {!event && (
        <section className="draft-cover">
          <h2>Cover image</h2>
          <CoverPicker
            event={{ id: "", type: data.type }}
            file={cover}
            onSelect={setCover}
            busy={action.isPending || upload.isPending}
          />
          {cover && (
            <button
              type="button"
              className="button secondary"
              onClick={() => setCover(undefined)}
              disabled={upload.isPending}
            >
              Discard preview
            </button>
          )}
        </section>
      )}
      <div className="form-actions">
        <Link
          className="button secondary"
          to={event ? "/organizer/events/" + event.id : "/organizer/events"}
        >
          Cancel
        </Link>
        <Save
          pending={action.isPending || upload.isPending}
          label={
            createdId
              ? cover
                ? "Retry cover upload"
                : "Open draft"
              : event
                ? "Save event"
                : "Create draft"
          }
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
          <BackLink
            fallback="/events"
            label="Back to events"
            from={["/events", "/me/subscriptions"]}
          />
          <EventCover event={q.data.event} className="detail-cover" />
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
            <>
              <SubscriptionButton event={q.data.event} />
              <EventParticipation
                event={q.data.event}
                venues={q.data.venues}
                confirmed={q.data.confirmed}
              />
            </>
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

function SubscriptionButton({ event }: { event: Event }) {
  const subscribed = !!event.subscribed;
  const change = useAction("changeSubscription", ({ remove }) =>
    remove ? "Unsubscribed" : "Subscribed",
  );
  if (event.status === "CANCELLED" && !subscribed) return null;
  return (
    <>
      <button
        type="button"
        className={"button secondary" + (subscribed ? " subscribed" : "")}
        aria-label={
          (subscribed ? "Unsubscribe from " : "Subscribe to ") + event.title
        }
        aria-pressed={subscribed}
        disabled={change.isPending}
        onClick={() =>
          void change.run({ eventId: event.id, remove: subscribed })
        }
      >
        {subscribed ? "Subscribed" : "Subscribe"}
      </button>
      <ErrorMessage error={change.error} />
    </>
  );
}
