import {
  NavLink,
  Link,
  Navigate,
  Outlet,
  Route,
  Routes,
  useLocation,
  useNavigate,
} from "react-router-dom";
import {
  CalendarDays,
  Users,
  MapPin,
  Mic2,
  Ticket,
  ListChecks,
  LayoutGrid,
  LogOut,
  RefreshCcw,
  PanelLeft,
  UserRound,
} from "lucide-react";
import { useState } from "react";
import { useApp, useAction, useRead } from "./state";
import { isDemo, demo } from "../api/client";
import { Confirm, Empty, ErrorMessage } from "../shared/ui";
import { date, time } from "../shared/time";
import type { Role } from "../api/contracts/types";
import { Login, UsersPage } from "../features/access/Access";
import { ResourcesPage } from "../features/resources/Resources";
import { EventList, EventEditor, EventDetail } from "../features/events/Events";
import { WorkspacePage } from "../features/events/Workspace";
import { MyParticipation } from "../features/participation/Personal";
import {
  NotificationFeed,
  NotificationBell,
  Notices,
} from "../features/participation/Inbox";
import { ProfilePage } from "../features/access/Profile";
import { OrganizerCalendarPage } from "../features/calendar/OrganizerCalendar";
import { StaffPage } from "../features/operations/Staff";
export const home = (role: Role) =>
  ({
    ADMIN: "/admin/users",
    ORGANIZER: "/organizer/events",
    STAFF: "/staff/events",
    ATTENDEE: "/events",
  })[role];
function Guard({ roles }: { roles: Role[] }) {
  const { user } = useApp(),
    location = useLocation();
  if (!user)
    return (
      <Navigate
        to={"/login?next=" + encodeURIComponent(location.pathname)}
        replace
      />
    );
  if (!roles.includes(user.role))
    return (
      <Empty title="This page belongs to another role">
        <Link className="button primary" to={home(user.role)}>
          Open my workspace
        </Link>
      </Empty>
    );
  return <Outlet />;
}
function Shell() {
  const { user } = useApp();
  return (
    <NotificationFeed key={user?.id ?? "guest"}>
      <ShellContent />
    </NotificationFeed>
  );
}
function ShellContent() {
  const { user, announce } = useApp(),
    logout = useAction("logout", "Signed out"),
    nav = useNavigate();
  const meta = useRead("meta"),
    [mobile, setMobile] = useState(false);
  const items =
    user?.role === "ADMIN"
      ? [{ to: "/admin/users", text: "Users & roles", icon: Users }]
      : user?.role === "ORGANIZER"
        ? [
            { to: "/organizer/events", text: "My events", icon: LayoutGrid },
            { to: "/organizer/calendar", text: "Calendar", icon: CalendarDays },
            { to: "/organizer/venues", text: "Venues & rooms", icon: MapPin },
            { to: "/organizer/speakers", text: "Speakers", icon: Mic2 },
          ]
        : user?.role === "STAFF"
          ? [{ to: "/staff/events", text: "Assigned events", icon: ListChecks }]
          : [
              { to: "/events", text: "Explore events", icon: CalendarDays },
              ...(user
                ? [
                    {
                      to: "/me/registrations",
                      text: "My registrations",
                      icon: Ticket,
                    },
                    {
                      to: "/me/subscriptions",
                      text: "Subscribed events",
                      icon: LayoutGrid,
                    },
                  ]
                : []),
            ];
  return (
    <div className="app-shell">
      <a className="skip" href="#main">
        Skip to content
      </a>
      <aside className={"sidebar " + (mobile ? "expanded" : "")}>
        <Link className="brand" to={user ? home(user.role) : "/events"}>
          <span className="brand-mark">
            <span />
            <span />
            <span />
            <span />
          </span>
          ecms<span className="brand-period">.</span>
        </Link>
        <span className="sidebar-label">
          {user
            ? {
                ADMIN: "Administration",
                ORGANIZER: "Organizer workspace",
                STAFF: "Event operations",
                ATTENDEE: "Your event space",
              }[user.role]
            : "Discover & attend"}
        </span>
        <nav aria-label="Main navigation">
          {items.map(({ to, text, icon: Icon }) => (
            <NavLink key={to} to={to} onClick={() => setMobile(false)}>
              <Icon size={19} />
              {text}
            </NavLink>
          ))}
          {user && user.role !== "ATTENDEE" && (
            <Link to="/events" onClick={() => setMobile(false)}>
              <LayoutGrid size={19} />
              Explore events
            </Link>
          )}
        </nav>
        <div className="sidebar-bottom">
          {isDemo && (
            <div className="demo-summary">
              <span className="demo-tag">Demo data</span>
              <p>
                {meta.data && (
                  <>
                    {date(meta.data.now)}
                    <br />
                    {time(meta.data.now)} · GMT+7
                  </>
                )}
              </p>
              <Confirm
                label="Reset demo"
                title="Reset all demonstration data?"
                onConfirm={async () => {
                  await demo?.reset();
                  nav("/login");
                  announce("Demo restored. Choose an account to begin.");
                }}
              >
                <>
                  This restores the original events, accounts, bookings and
                  attendance across all open demo tabs.
                </>
              </Confirm>
            </div>
          )}
          {user ? (
            <div className="account">
              <span className="avatar">
                {user.displayName
                  .split(" ")
                  .map((x) => x[0])
                  .slice(0, 2)
                  .join("")}
              </span>
              <div>
                <strong>{user.displayName}</strong>
                <small>{user.role.toLowerCase()}</small>
                <NavLink
                  className="account-profile"
                  to="/profile"
                  onClick={() => setMobile(false)}
                >
                  <UserRound size={14} /> My Profile
                </NavLink>
              </div>
              <button
                className="icon-button"
                aria-label="Sign out"
                disabled={logout.isPending}
                onClick={async () => {
                  const result = await logout.run({});
                  if (result !== undefined) nav("/login");
                }}
              >
                <LogOut size={18} />
              </button>
            </div>
          ) : (
            <Link className="button primary" to="/login">
              Sign in
            </Link>
          )}
        </div>
      </aside>
      <div className="main-column">
        <header className="topbar">
          <button
            className="icon-button menu-button"
            aria-label="Toggle navigation"
            onClick={() => setMobile(!mobile)}
          >
            <PanelLeft size={21} />
          </button>
          <span>Event & Conference Management</span>
          <div className="topbar-actions">
            {user && (
              <>
                <Link
                  className="icon-button"
                  aria-label="Account profile"
                  to="/profile"
                >
                  <UserRound size={19} />
                </Link>
                <NotificationBell />
              </>
            )}
            {isDemo && (
              <Link to="/login" className="switch-link">
                <RefreshCcw size={14} /> Switch demo account
              </Link>
            )}
          </div>
        </header>
        <main id="main" tabIndex={-1}>
          <ErrorMessage error={logout.error} />
          <Outlet />
        </main>
        <footer className="app-footer">
          <span>ECMS · A space for shared ideas</span>
        </footer>
      </div>
    </div>
  );
}
export function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route element={<Shell />}>
        <Route index element={<Navigate to="/events" replace />} />
        <Route path="/events" element={<EventList audience="public" />} />
        <Route path="/events/:eid/*" element={<EventDetail />} />
        <Route
          element={
            <Guard roles={["ADMIN", "ORGANIZER", "STAFF", "ATTENDEE"]} />
          }
        >
          <Route path="/profile" element={<ProfilePage />} />
          <Route path="/me/notifications" element={<Notices />} />
        </Route>
        <Route element={<Guard roles={["ADMIN"]} />}>
          <Route path="/admin/users/*" element={<UsersPage />} />
        </Route>
        <Route element={<Guard roles={["ORGANIZER"]} />}>
          <Route
            path="/organizer/events"
            element={<EventList audience="owner" />}
          />
          <Route
            path="/organizer/calendar"
            element={<OrganizerCalendarPage />}
          />
          <Route path="/organizer/events/new" element={<EventEditor />} />
          <Route path="/organizer/events/:eid/edit" element={<EventEditor />} />
          <Route path="/organizer/events/:eid/*" element={<WorkspacePage />} />
          <Route
            path="/organizer/venues/*"
            element={<ResourcesPage kind="venues" />}
          />
          <Route
            path="/organizer/rooms/*"
            element={<ResourcesPage kind="rooms" />}
          />
          <Route
            path="/organizer/speakers/*"
            element={<ResourcesPage kind="speakers" />}
          />
        </Route>
        <Route element={<Guard roles={["STAFF"]} />}>
          <Route
            path="/staff/events"
            element={<EventList audience="staff" />}
          />
          <Route path="/staff/events/:eid/*" element={<StaffPage />} />
        </Route>
        <Route element={<Guard roles={["ATTENDEE"]} />}>
          <Route path="/me/registrations/*" element={<MyParticipation />} />
          <Route
            path="/me/reservations"
            element={<Navigate to="/me/registrations" replace />}
          />
          <Route
            path="/me/agenda"
            element={<Navigate to="/me/subscriptions" replace />}
          />
          <Route
            path="/me/subscriptions"
            element={<EventList audience="subscribed" />}
          />
        </Route>
        <Route
          path="*"
          element={
            <Empty title="Page unavailable">
              <Link to="/events">Explore events</Link>
            </Empty>
          }
        />
      </Route>
    </Routes>
  );
}
