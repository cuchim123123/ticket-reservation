import { Bell, X } from "lucide-react";
import {
  createContext,
  useContext,
  useEffect,
  useRef,
  useState,
  type ReactNode,
} from "react";
import { Link, useLocation } from "react-router-dom";
import { useInfiniteQuery, useQueryClient } from "@tanstack/react-query";
import { useApp, useRead } from "../../app/state";
import { api, isDemo } from "../../api/client";
import type { Inbox, InboxItem } from "../../api/contracts/types";
import { BackLink, ErrorMessage, PageTitle } from "../../shared/ui";
import { date, time } from "../../shared/time";

const MAX_TOASTS = 3;
const configuredDuration = Number(import.meta.env.VITE_NOTIFICATION_TOAST_MS);
const NOTIFICATION_TOAST_MS =
  configuredDuration > 0 ? configuredDuration : 8000;
const Feed = createContext<Inbox | null>(null);

export function NotificationFeed({ children }: { children: ReactNode }) {
  const { user } = useApp();
  const client = useQueryClient();
  const identity = user?.id;
  const [snapshot, setSnapshot] = useState<Inbox | null>(null);
  const [toasts, setToasts] = useState<InboxItem[]>([]);
  useEffect(() => {
    if (!identity || isDemo) return;
    const stream = new EventSource("/api/v1/me/notifications/stream");
    const seen = new Set<string>();
    const timers = new Map<string, number>();
    function receive(event: MessageEvent<string>) {
      const data = JSON.parse(event.data) as Inbox;
      const live = event.type === "update";
      const newItems = data.items.filter((item) => !seen.has(item.id));
      data.items.forEach((item) => seen.add(item.id));
      setSnapshot((previous) => {
        if (!live) return null;
        const recent = new Set(
          [...newItems, ...(previous?.items ?? [])].map((item) => item.id),
        );
        return {
          ...data,
          items: data.items.filter((item) => recent.has(item.id)),
        };
      });
      client.setQueryData(["api", identity, "unreadNotices", {}, user?.role], {
        unreadCount: data.unreadCount,
      });
      if (!live || !newItems.length)
        void client.invalidateQueries({ queryKey: ["api", identity, "inbox"] });
      if (!live) return;
      const newest = newItems.slice(0, MAX_TOASTS);
      if (!newest.length) return;
      setToasts((existing) => [...newest, ...existing].slice(0, MAX_TOASTS));
      for (const item of newest)
        timers.set(
          item.id,
          window.setTimeout(() => {
            timers.delete(item.id);
            setToasts((existing) =>
              existing.filter((entry) => entry.id !== item.id),
            );
          }, NOTIFICATION_TOAST_MS),
        );
      if (seen.size > 512) {
        seen.clear();
        data.items.forEach((item) => seen.add(item.id));
      }
    }
    stream.addEventListener("snapshot", receive);
    stream.addEventListener("update", receive);
    return () => {
      stream.close();
      timers.forEach((timer) => window.clearTimeout(timer));
    };
  }, [client, identity, user?.role]);
  return (
    <Feed.Provider value={snapshot}>
      {children}
      <div className="live-toasts" aria-live="polite">
        {toasts.map((item) => (
          <div className="notification-toast" key={item.id}>
            <Bell size={19} />
            <div>
              <strong>{item.title}</strong>
              <p>{item.message}</p>
              <Link
                to={"/events/" + item.eventId}
                onClick={() =>
                  setToasts((old) => old.filter((x) => x.id !== item.id))
                }
              >
                View event
              </Link>
            </div>
            <button
              type="button"
              className="icon-button"
              aria-label="Dismiss notification"
              onClick={() =>
                setToasts((old) => old.filter((x) => x.id !== item.id))
              }
            >
              <X size={16} />
            </button>
          </div>
        ))}
      </div>
    </Feed.Provider>
  );
}

export function NotificationBell() {
  const [open, setOpen] = useState(false);
  const container = useRef<HTMLDivElement>(null);
  const trigger = useRef<HTMLButtonElement>(null);
  const location = useLocation();
  const count = useRead("unreadNotices");
  const unread = count.data?.unreadCount ?? 0;
  useEffect(() => setOpen(false), [location.key]);
  useEffect(() => {
    if (!open) return;
    function outside(e: PointerEvent) {
      if (!container.current?.contains(e.target as Node)) setOpen(false);
    }
    function escape(e: KeyboardEvent) {
      if (e.key !== "Escape") return;
      setOpen(false);
      trigger.current?.focus();
    }
    document.addEventListener("pointerdown", outside);
    document.addEventListener("keydown", escape);
    return () => {
      document.removeEventListener("pointerdown", outside);
      document.removeEventListener("keydown", escape);
    };
  }, [open]);
  return (
    <div className="notification-anchor" ref={container}>
      <button
        ref={trigger}
        type="button"
        className="icon-button notification-bell"
        aria-label={
          unread ? `Notifications, ${unread} unread` : "Notifications"
        }
        aria-expanded={open}
        onClick={() => setOpen(!open)}
      >
        <Bell size={21} />
        {unread > 0 && (
          <span className="notification-badge" aria-hidden="true">
            {unread > 99 ? "99+" : unread}
          </span>
        )}
      </button>
      {open && (
        <section
          className="surface notification-dropdown"
          aria-label="Notifications"
          id="bell-inbox"
        >
          <InboxList dropdown />
          <Link
            className="button secondary"
            to="/me/notifications"
            state={{ back: location.pathname + location.search }}
          >
            View all
          </Link>
        </section>
      )}
    </div>
  );
}

export function Notices() {
  const [unread, setUnread] = useState(false);
  return (
    <>
      <BackLink
        fallback="/profile"
        from={[
          "/events",
          "/me/subscriptions",
          "/me/registrations",
          "/profile",
          "/organizer/calendar",
          "/organizer/events",
          "/staff/events",
          "/admin/users",
        ]}
      />
      <PageTitle title="Notifications" />
      <div className="tabs" aria-label="Notifications filter">
        <button
          type="button"
          className={!unread ? "active" : ""}
          aria-pressed={!unread}
          onClick={() => setUnread(false)}
        >
          All
        </button>
        <button
          type="button"
          className={unread ? "active" : ""}
          aria-pressed={unread}
          onClick={() => setUnread(true)}
        >
          Unread
        </button>
      </div>
      <InboxList unread={unread} />
    </>
  );
}

function InboxList({
  dropdown = false,
  unread = false,
}: {
  dropdown?: boolean;
  unread?: boolean;
}) {
  const { user } = useApp();
  const client = useQueryClient();
  const identity = user?.id;
  const count = useRead("unreadNotices");
  const feed = useContext(Feed);
  const sentinel = useRef<HTMLDivElement>(null);
  const scroller = useRef<HTMLDivElement>(null);
  const acknowledged = useRef(new Set<string>());
  const [error, setError] = useState<unknown>();
  const [reading, setReading] = useState(false);
  const query = useInfiniteQuery({
    queryKey: ["api", identity, "inbox", unread],
    initialPageParam: undefined as string | undefined,
    queryFn: ({ pageParam }) =>
      api.read("inbox", {
        cursor: pageParam,
        unread: unread ? "true" : undefined,
      }),
    getNextPageParam: (page) => page.nextCursor ?? undefined,
  });
  const { hasNextPage, isFetching, fetchNextPage, isFetchNextPageError } =
    query;
  const combined = new Map<string, InboxItem>();
  const loaded = query.data?.pages.flatMap((page) => page.items) ?? [];
  if (query.data && feed && !unread)
    feed.items.forEach((item) => combined.set(item.id, item));
  loaded.forEach((item) => {
    if (!combined.has(item.id)) combined.set(item.id, item);
  });
  const items = [...combined.values()];
  const markable = dropdown
    ? items
        .filter((item) => !item.readAt)
        .map((item) => item.id)
        .join(",")
    : "";

  useEffect(() => {
    const node = sentinel.current;
    if (!node || !hasNextPage || isFetching || isFetchNextPageError) return;
    const observer = new IntersectionObserver(
      ([entry]) => {
        if (entry?.isIntersecting) void fetchNextPage({ cancelRefetch: false });
      },
      { root: dropdown ? scroller.current : null, rootMargin: "100px" },
    );
    observer.observe(node);
    return () => observer.disconnect();
  }, [hasNextPage, isFetching, isFetchNextPageError, fetchNextPage, dropdown]);

  useEffect(() => {
    const ids = markable
      .split(",")
      .filter((id) => id && !acknowledged.current.has(id))
      .slice(0, 100);
    if (!ids.length || !identity) return;
    ids.forEach((id) => acknowledged.current.add(id));
    void api
      .command("readNotices", { ids })
      .then(() => {
        if (!isDemo)
          return client.invalidateQueries({
            queryKey: ["api", identity, "inbox"],
          });
      })
      .then(() =>
        client.invalidateQueries({
          queryKey: ["api", identity, "unreadNotices"],
        }),
      )
      .catch((e) => {
        ids.forEach((id) => acknowledged.current.delete(id));
        setError(e);
      });
  }, [client, identity, markable]);

  async function mark(ids?: string[]) {
    setReading(true);
    setError(undefined);
    try {
      if (ids) await api.command("readNotices", { ids });
      else await api.command("readAllNotices", {});
      await Promise.all([
        client.invalidateQueries({ queryKey: ["api", identity, "inbox"] }),
        client.invalidateQueries({
          queryKey: ["api", identity, "unreadNotices"],
        }),
      ]);
    } catch (e) {
      setError(e);
    } finally {
      setReading(false);
    }
  }
  return (
    <>
      <div className="section-heading notification-heading">
        {dropdown && <h2>Notifications</h2>}
        <button
          className="button secondary"
          type="button"
          disabled={reading || !count.data?.unreadCount}
          onClick={() => void mark()}
        >
          Mark all as read
        </button>
      </div>
      <ErrorMessage error={error ?? query.error} />
      {query.isError && (
        <button
          className="button secondary"
          type="button"
          onClick={() =>
            void (query.isFetchNextPageError
              ? fetchNextPage()
              : query.refetch())
          }
        >
          Retry
        </button>
      )}
      <div className="notification-list" ref={scroller}>
        {items.map((item) => (
          <article
            className="notification-row"
            data-unread={!item.readAt || undefined}
            key={item.id}
          >
            <Link to={"/events/" + item.eventId}>
              <strong>{item.title}</strong>
              <p>{item.message}</p>
              <small>
                {date(item.createdAt)} · {time(item.createdAt)}
              </small>
            </Link>
            {!dropdown && !item.readAt && (
              <button
                className="button secondary"
                type="button"
                disabled={reading}
                onClick={() => void mark([item.id])}
              >
                Mark as read
              </button>
            )}
          </article>
        ))}
        {query.isPending || query.isFetchingNextPage ? (
          <p role="status">Loading notifications…</p>
        ) : null}
        {query.data && !items.length && (
          <p className="muted">
            {unread ? "No unread notifications" : "No notifications"}
          </p>
        )}
        {items.length > 0 && !hasNextPage && (
          <p className="muted">No more notifications</p>
        )}
        <div ref={sentinel} />
      </div>
    </>
  );
}
