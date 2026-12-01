import { useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { MapPin, Mic2, Plus, X } from "lucide-react";
import { useAction, useRead } from "../../app/state";
import type {
  Resources,
  Venue,
  Room,
  Speaker,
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
export function ResourcesPage({ kind }: { kind: keyof Resources }) {
  const location = useLocation(),
    navigate = useNavigate();
  const [search, setSearch] = useState(""),
    [page, setPage] = useState(0),
    [active, setActive] = useState("");
  const root = "/organizer/" + kind,
    segment = location.pathname
      .slice(root.length)
      .split("/")
      .filter(Boolean)[0];
  const title =
    kind === "venues"
      ? "Venues & rooms"
      : kind === "rooms"
        ? "Rooms"
        : "Speakers";
  const q = useRead("resourcePage", {
    kind,
    page,
    pageSize: 10,
    q: search,
    active,
    sort: "name",
  });
  const detail = useRead(
    "resource",
    { kind, id: segment },
    !!segment && segment !== "new",
  );
  const venues = useRead("venueOptions", {}, kind === "rooms");
  const items = q.data?.items ?? [];
  const item = detail.data ?? undefined;
  return (
    <>
      <PageTitle
        eyebrow="Resource library"
        title={title}
        description={
          kind === "speakers"
            ? "The people behind your sessions."
            : "Spaces for every conversation."
        }
      >
        <Link className="button primary" to={root + "/new"}>
          <Plus size={18} />
          Add {kind.slice(0, -1)}
        </Link>
      </PageTitle>
      {kind !== "speakers" && (
        <div className="tabs">
          <Link
            to="/organizer/venues"
            className={kind === "venues" ? "active" : ""}
          >
            Venues
          </Link>
          <Link
            to="/organizer/rooms"
            className={kind === "rooms" ? "active" : ""}
          >
            Rooms
          </Link>
        </div>
      )}
      <QueryState pending={q.isPending} error={q.error} retry={q.refetch}>
        <div className="surface">
          <div className="filters">
            <SearchField
              value={search}
              onChange={(s) => {
                setSearch(s);
                setPage(0);
              }}
              placeholder={"Search " + kind}
            />
            <select
              aria-label="Resource status"
              value={active}
              onChange={(e) => {
                setActive(e.target.value);
                setPage(0);
              }}
            >
              <option value="">All statuses</option>
              <option value="true">Active</option>
              <option value="false">Inactive</option>
            </select>
          </div>
          <div className="resource-list">
            {items.map((x) => (
              <div className="resource-row" key={x.id}>
                <span className="resource-icon">
                  {kind === "speakers" ? (
                    <Mic2 size={22} />
                  ) : (
                    <MapPin size={22} />
                  )}
                </span>
                <div>
                  <Link className="row-title" to={root + "/" + x.id + "/edit"}>
                    {x.name}
                  </Link>
                  <p>
                    {"venueId" in x
                      ? venues.data?.find((v) => v.id === x.venueId)?.name
                      : "address" in x
                        ? x.address
                        : x.bio}
                  </p>
                </div>
                {"capacity" in x && <span>{x.capacity} places</span>}
                <Status value={x.active ? "ACTIVE" : "INACTIVE"} />
                <Link to={root + "/" + x.id + "/edit"}>Edit</Link>
              </div>
            ))}
          </div>
          {!items.length && (
            <Empty title={"No matching " + kind}>
              <button
                className="button secondary"
                onClick={() => {
                  setSearch("");
                  setActive("");
                }}
              >
                Clear filters
              </button>
            </Empty>
          )}
          <Pagination total={q.data?.total ?? 0} page={page} onPage={setPage} />
        </div>
        {segment &&
          (segment === "new" || !detail.isPending) &&
          (kind !== "rooms" || venues.isSuccess) &&
          q.data &&
          (segment === "new" || item ? (
            <ResourceEditor
              key={kind + segment}
              kind={kind}
              item={item}
              venues={venues.data ?? []}
              close={() => navigate(root)}
            />
          ) : (
            <Empty title="Resource unavailable" />
          ))}
      </QueryState>
    </>
  );
}
function ResourceEditor({
  kind,
  item,
  venues,
  close,
}: {
  kind: keyof Resources;
  item?: Venue | Room | Speaker;
  venues: Venue[];
  close: () => void;
}) {
  const [name, setName] = useState(item?.name ?? ""),
    [active, setActive] = useState(item?.active ?? true);
  const [address, setAddress] = useState(
    item && "address" in item ? item.address : "",
  );
  const [venueId, setVenueId] = useState(
    item && "venueId" in item ? item.venueId : (venues[0]?.id ?? ""),
  );
  const [capacity, setCapacity] = useState(
    item && "capacity" in item ? item.capacity : 20,
  );
  const [bio, setBio] = useState(item && "bio" in item ? item.bio : ""),
    [contactEmail, setEmail] = useState(
      item && "contactEmail" in item ? item.contactEmail : "",
    );
  const v = useAction("saveVenue"),
    r = useAction("saveRoom"),
    s = useAction("saveSpeaker");
  const action = kind === "venues" ? v : kind === "rooms" ? r : s;
  return (
    <section className="surface editor-surface">
      <div className="section-heading">
        <h2>
          {item ? "Edit" : "Add"} {kind.slice(0, -1)}
        </h2>
        <button
          className="icon-button"
          aria-label="Close editor"
          onClick={close}
        >
          <X size={20} />
        </button>
      </div>
      <ErrorMessage error={action.error} />
      <form
        onSubmit={async (e) => {
          e.preventDefault();
          const result =
            kind === "venues"
              ? await v.run({ id: item?.id, data: { name, address, active } })
              : kind === "rooms"
                ? await r.run({
                    id: item?.id,
                    data: { name, venueId, capacity, active },
                  })
                : await s.run({
                    id: item?.id,
                    data: { name, bio, contactEmail, active },
                  });
          if (result) close();
        }}
      >
        <div className="form-grid">
          <Field label="Name">
            <input
              required
              value={name}
              onChange={(e) => setName(e.target.value)}
            />
          </Field>
          {kind === "venues" && (
            <Field label="Address">
              <input
                value={address}
                onChange={(e) => setAddress(e.target.value)}
              />
            </Field>
          )}
          {kind === "rooms" && (
            <>
              <Field label="Venue">
                <select
                  disabled={!!item}
                  required
                  value={venueId}
                  onChange={(e) => setVenueId(e.target.value)}
                >
                  {venues.map((x) => (
                    <option key={x.id} value={x.id}>
                      {x.name}
                      {!x.active ? " · Inactive" : ""}
                    </option>
                  ))}
                </select>
              </Field>
              <Field label="Capacity">
                <input
                  type="number"
                  min={1}
                  step={1}
                  required
                  value={capacity}
                  onChange={(e) => setCapacity(e.target.valueAsNumber)}
                />
              </Field>
            </>
          )}
          {kind === "speakers" && (
            <>
              <Field label="Biography">
                <textarea
                  value={bio}
                  onChange={(e) => setBio(e.target.value)}
                />
              </Field>
              <Field label="Contact email">
                <input
                  type="email"
                  value={contactEmail}
                  onChange={(e) => setEmail(e.target.value)}
                />
              </Field>
            </>
          )}
        </div>
        <label className="check">
          <input
            type="checkbox"
            checked={active}
            onChange={(e) => setActive(e.target.checked)}
          />
          Active
        </label>
        <div className="form-actions">
          <button type="button" className="button secondary" onClick={close}>
            Cancel
          </button>
          <Save pending={action.isPending} />
        </div>
      </form>
    </section>
  );
}
