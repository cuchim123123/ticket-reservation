import { useState } from "react";
import { SlidersHorizontal } from "lucide-react";
import { eventTypes } from "../../api/contracts/types";
import { Field, SearchField } from "../../shared/ui";
import { pretty } from "../../shared/time";

export const defaultFilters = {
  q: "",
  type: "",
  status: "",
  sort: "startsAt",
  phase: "",
  registration: "",
  venue: "",
  from: "",
  to: "",
  space: "",
};
type Filters = typeof defaultFilters;

export function DiscoveryFilters({
  filters,
  audience,
  total,
  onChange,
}: {
  filters: Filters;
  audience: "public" | "subscribed" | "owner" | "staff";
  total: number;
  onChange: (value: Filters) => void;
}) {
  const [expanded, setExpanded] = useState(false);
  const publicList = audience === "public" || audience === "subscribed";
  const staff = audience === "staff";
  const active = Object.entries(filters).filter(
    ([key, value]) =>
      !["sort", "q", "type", ...(publicList ? ["registration"] : [])].includes(
        key,
      ) && !!value,
  ).length;
  function change(key: keyof Filters, value: string) {
    const next = { ...filters, [key]: value };
    if (next.from && next.to && next.from > next.to) {
      if (key === "from") next.to = "";
      if (key === "to") next.from = "";
    }
    onChange(next);
  }
  return (
    <section
      className="discovery-filters"
      aria-label="Search and filter events"
    >
      <div className="filters event-filters">
        <SearchField
          value={filters.q}
          onChange={(q) => change("q", q)}
          placeholder="Search events"
        />
        {publicList && (
          <select
            aria-label="Registration window"
            value={filters.registration}
            onChange={(e) => change("registration", e.target.value)}
          >
            <option value="">All</option>
            <option value="open">Open</option>
            <option value="closed">Closed</option>
          </select>
        )}
        {!staff && (
          <select
            aria-label="Event type"
            value={filters.type}
            onChange={(e) => change("type", e.target.value)}
          >
            <option value="">All types</option>
            {eventTypes.map((t) => (
              <option key={t} value={t}>
                {pretty(t)}
              </option>
            ))}
          </select>
        )}
        <select
          aria-label="Sort events"
          value={filters.sort}
          onChange={(e) => change("sort", e.target.value)}
        >
          <option value="startsAt">Start · earliest first</option>
          <option value="-startsAt">Start · latest first</option>
          <option value="title">Title · A to Z</option>
          {!staff && (
            <>
              <option value="-publishedAt">Recently published</option>
              <option value="-seatsLeft">Most places left</option>
            </>
          )}
        </select>
        <button
          type="button"
          className="button secondary"
          aria-expanded={expanded}
          onClick={() => setExpanded(!expanded)}
        >
          <SlidersHorizontal size={16} /> Filters
          {active > 0 ? " · " + active : ""}
        </button>
        <span className="result-count" aria-live="polite">
          {total} {total === 1 ? "event" : "events"}
        </span>
      </div>
      {expanded && (
        <div className="surface discovery-filter-panel">
          {!publicList && (
            <Field label="Status">
              <select
                value={filters.status}
                onChange={(e) => change("status", e.target.value)}
              >
                <option value="">All statuses</option>
                {[
                  "DRAFT",
                  "PUBLISHED",
                  "ONGOING",
                  "COMPLETED",
                  "CANCELLED",
                ].map((s) => (
                  <option key={s} value={s}>
                    {pretty(s)}
                  </option>
                ))}
              </select>
            </Field>
          )}
          {!staff && (
            <>
              {!publicList && (
                <>
                  <Field label="When">
                    <select
                      value={filters.phase}
                      onChange={(e) => change("phase", e.target.value)}
                    >
                      <option value="">Any time</option>
                      <option value="upcoming">Upcoming</option>
                      <option value="ongoing">Happening now</option>
                      <option value="past">Past</option>
                    </select>
                  </Field>
                  <Field label="Registration">
                    <select
                      value={filters.registration}
                      onChange={(e) => change("registration", e.target.value)}
                    >
                      <option value="">Any registration window</option>
                      <option value="open">Open</option>
                      <option value="closed">Closed</option>
                    </select>
                  </Field>
                  <Field label="Availability">
                    <select
                      value={filters.space}
                      onChange={(e) => change("space", e.target.value)}
                    >
                      <option value="">Any capacity</option>
                      <option value="available">Places left</option>
                      <option value="full">Full</option>
                    </select>
                  </Field>
                </>
              )}
              <Field label="Venue">
                <input
                  placeholder="Venue name"
                  maxLength={160}
                  value={filters.venue}
                  onChange={(e) => change("venue", e.target.value)}
                />
              </Field>
              <fieldset className="date-range">
                <legend>Date range</legend>
                <Field label="From date">
                  <input
                    type="date"
                    value={filters.from}
                    max={filters.to || undefined}
                    onChange={(e) => change("from", e.target.value)}
                  />
                </Field>
                <Field label="Through date">
                  <input
                    type="date"
                    value={filters.to}
                    min={filters.from || undefined}
                    onChange={(e) => change("to", e.target.value)}
                  />
                </Field>
              </fieldset>
            </>
          )}
          {active > 0 && (
            <button
              type="button"
              className="button secondary"
              onClick={() =>
                onChange({
                  ...defaultFilters,
                  q: filters.q,
                  sort: filters.sort,
                  type: filters.type,
                  registration: publicList ? filters.registration : "",
                })
              }
            >
              Clear filters
            </button>
          )}
        </div>
      )}
    </section>
  );
}
