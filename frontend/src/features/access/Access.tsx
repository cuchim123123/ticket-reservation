import { useState } from "react";
import {
  Link,
  useLocation,
  useNavigate,
  useSearchParams,
} from "react-router-dom";
import { CalendarDays, LockKeyhole, Plus, X } from "lucide-react";
import { useAction, useApp, useRead } from "../../app/state";
import { home } from "../../app/App";
import { demo } from "../../api/client";
import { roles, type User, type UserInput } from "../../api/contracts/types";
import { BrandIcon, BrandIconCredit } from "../../shared/BrandIcon";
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
export function Login() {
  const [email, setEmail] = useState(""),
    [password, setPassword] = useState(""),
    action = useAction("login", "Welcome back");
  const navigate = useNavigate(),
    [params] = useSearchParams(),
    { user } = useApp();
  async function signIn(address: string, pass: string) {
    const result = await action.run({ email: address, password: pass });
    if (result) {
      const next = params.get("next");
      navigate(
        next?.startsWith("/") && !next.startsWith("//")
          ? next
          : home(result.role),
      );
    }
  }
  return (
    <div className="login-page">
      <section className="login-story">
        <Link className="brand light" to="/events">
          <BrandIcon />
          ecms.
        </Link>
        <div>
          <p className="eyebrow">Bring people. Build ideas.</p>
          <h1>
            Good events
            <br />
            start here.
          </h1>
          <p>
            From the first session to the final check-in.
            <br />
            One connected space for every part of your event.
          </p>
          <div className="story-schedule">
            <span>DESIGN PRACTICE DAY</span>
            <div>
              <b>09:00</b>
              <div>
                <strong>Opening perspectives</strong>
                <small>Main Hall · Open access</small>
              </div>
            </div>
            <div>
              <b>10:30</b>
              <div>
                <strong>Design Review</strong>
                <small>Lab B · Reserved admission</small>
              </div>
            </div>
            <div>
              <b>13:00</b>
              <div>
                <strong>Ideas in practice</strong>
                <small>Main Hall · Open access</small>
              </div>
            </div>
          </div>
        </div>
        <small>Event & Conference Management System</small>
      </section>
      <section className="login-form">
        <Link className="text-link" to="/events">
          <CalendarDays size={17} />
          Explore public events
        </Link>
        <div className="login-inner">
          <LockKeyhole size={28} className="teal" />
          <h2>Welcome back</h2>
          <p className="muted">Sign in to your event space.</p>
          <ErrorMessage error={action.error} />
          <form
            onSubmit={(e) => {
              e.preventDefault();
              void signIn(email, password);
            }}
          >
            <Field label="Email address">
              <input
                type="email"
                value={email}
                autoComplete="username"
                required
                onChange={(e) => setEmail(e.target.value)}
              />
            </Field>
            <Field label="Password">
              <input
                type="password"
                value={password}
                autoComplete="current-password"
                required
                onChange={(e) => setPassword(e.target.value)}
              />
            </Field>
            <button className="button primary full" disabled={action.isPending}>
              {action.isPending ? "Signing in…" : "Sign in"}
            </button>
          </form>
          {user && (
            <Link className="text-link" to={home(user.role)}>
              Continue as {user.displayName}
            </Link>
          )}
          {demo && (
            <div className="demo-access">
              <div className="section-label">
                <span>Try the shared demo</span>
                <small>Choose a role</small>
              </div>
              <div className="demo-grid">
                {demo.accounts.map((a) => (
                  <button
                    key={a.email}
                    disabled={action.isPending}
                    onClick={() => void signIn(a.email, demo?.password ?? "")}
                  >
                    <strong>{a.label}</strong>
                    <small>{a.name}</small>
                  </button>
                ))}
              </div>
              <details>
                <summary>Demo credentials & other accounts</summary>
                <p>
                  Password for every seeded account <code>{demo.password}</code>
                </p>
                <p>
                  lan, minh, mai, bao, anh, desk, relief, admin <br />
                  @example.test
                </p>
                <small>Shared data. Each browser tab keeps its own role.</small>
              </details>
            </div>
          )}
        </div>
        <footer className="login-footer">
          <BrandIconCredit />
        </footer>
      </section>
    </div>
  );
}
export function UsersPage() {
  const location = useLocation(),
    navigate = useNavigate();
  const [search, setSearch] = useState(""),
    [role, setRole] = useState(""),
    [active, setActive] = useState(""),
    [page, setPage] = useState(0);
  const suffix = location.pathname
      .slice("/admin/users".length)
      .split("/")
      .filter(Boolean),
    editing = suffix.length > 0;
  const query = useRead("usersPage", {
    page,
    pageSize: 10,
    q: search,
    active,
    role,
    sort: "displayName",
  });
  const detail = useRead(
    "user",
    { id: suffix[0] },
    editing && suffix[0] !== "new",
  );
  const user = detail.data ?? undefined;
  const rows = query.data?.items ?? [];
  return (
    <>
      <PageTitle
        eyebrow="Administration"
        title="Users & roles"
        description="Manage accounts and access across your organization."
      >
        <Link className="button primary" to="/admin/users/new">
          <Plus size={18} />
          Create account
        </Link>
      </PageTitle>
      <QueryState
        pending={query.isPending}
        error={query.error}
        retry={query.refetch}
      >
        <div className="surface">
          <div className="filters">
            <SearchField
              value={search}
              onChange={(s) => {
                setSearch(s);
                setPage(0);
              }}
              placeholder="Search name or email"
            />
            <select
              aria-label="Filter role"
              value={role}
              onChange={(e) => {
                setRole(e.target.value);
                setPage(0);
              }}
            >
              <option value="">All roles</option>
              {roles.map((r) => (
                <option key={r}>{r}</option>
              ))}
            </select>
            <select
              aria-label="Filter active status"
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
          <div className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>Name</th>
                  <th>Email</th>
                  <th>Role</th>
                  <th>Access</th>
                  <th>
                    <span className="sr-only">Action</span>
                  </th>
                </tr>
              </thead>
              <tbody>
                {rows.map((u) => (
                  <tr key={u.id}>
                    <td>
                      <strong>{u.displayName}</strong>
                    </td>
                    <td>{u.email}</td>
                    <td>{u.role.toLowerCase()}</td>
                    <td>
                      <Status value={u.active ? "ACTIVE" : "INACTIVE"} />
                    </td>
                    <td>
                      <Link to={"/admin/users/" + u.id + "/edit"}>Edit</Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {!rows.length && (
            <Empty title="No matching accounts">
              <button
                className="button secondary"
                onClick={() => {
                  setSearch("");
                  setRole("");
                  setActive("");
                }}
              >
                Clear filters
              </button>
            </Empty>
          )}
          <Pagination
            page={page}
            total={query.data?.total ?? 0}
            onPage={setPage}
          />
        </div>
        {editing &&
          (suffix[0] === "new" || !detail.isPending) &&
          (suffix[0] === "new" || user ? (
            <UserEditor
              key={suffix[0]}
              user={user}
              close={() => navigate("/admin/users")}
            />
          ) : (
            <Empty title="Account unavailable" />
          ))}
      </QueryState>
    </>
  );
}
function UserEditor({ user, close }: { user?: User; close: () => void }) {
  const [data, setData] = useState<UserInput>(
    user ?? {
      email: "",
      displayName: "",
      role: "ATTENDEE",
      active: true,
      password: "",
    },
  );
  const action = useAction(
    "saveUser",
    user ? "Account updated" : "Account created",
  );
  const [confirm, setConfirm] = useState(false);
  return (
    <section className="surface editor-surface">
      <div className="section-heading">
        <h2>{user ? "Edit account" : "Create account"}</h2>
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
          if (user?.active && !data.active && !confirm) {
            setConfirm(true);
            return;
          }
          const result = await action.run({ id: user?.id, data });
          if (result) close();
        }}
      >
        <div className="form-grid">
          <Field label="Full name">
            <input
              value={data.displayName}
              required
              onChange={(e) =>
                setData({ ...data, displayName: e.target.value })
              }
            />
          </Field>
          <Field label="Email address">
            <input
              type="email"
              value={data.email}
              required
              onChange={(e) => setData({ ...data, email: e.target.value })}
            />
          </Field>
          <Field label="Role">
            <select
              value={data.role}
              onChange={(e) =>
                setData({ ...data, role: e.target.value as User["role"] })
              }
            >
              {roles.map((r) => (
                <option key={r}>{r}</option>
              ))}
            </select>
          </Field>
          {!user && (
            <Field label="Initial password">
              <input
                type="password"
                autoComplete="new-password"
                minLength={8}
                value={data.password}
                required
                onChange={(e) => setData({ ...data, password: e.target.value })}
              />
            </Field>
          )}
        </div>
        <label className="check">
          <input
            type="checkbox"
            checked={data.active}
            onChange={(e) => {
              setConfirm(false);
              setData({ ...data, active: e.target.checked });
            }}
          />
          Account is active
        </label>
        {confirm && (
          <p className="warning">
            This account will lose access. Submit again to confirm deactivation.
          </p>
        )}
        <div className="form-actions">
          <button type="button" className="button secondary" onClick={close}>
            Cancel
          </button>
          <Save
            pending={action.isPending}
            label={confirm ? "Confirm deactivation" : "Save account"}
          />
        </div>
      </form>
    </section>
  );
}
