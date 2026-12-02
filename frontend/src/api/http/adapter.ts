import { validateResponse, contractVersion } from "./validation";
import type {
  Api,
  Reads,
  Commands,
  CommandResults,
  ReadParams,
} from "../contracts/api";
import { ApiError, type Resources } from "../contracts/types";
export function createHttpApi(): Api {
  let csrf: { token: string; headerName: string } | undefined;
  let serverNow = new Date().toISOString();
  async function request<T>(
    path: string,
    method = "GET",
    data?: unknown,
  ): Promise<T> {
    if (method !== "GET" && !csrf) csrf = await request("/auth/csrf");
    let response: Response;
    try {
      response = await fetch("/api/v1" + path, {
        method,
        credentials: "same-origin",
        headers: {
          Accept: "application/json",
          ...(data === undefined || data instanceof FormData
            ? {}
            : { "Content-Type": "application/json" }),
          ...(method !== "GET" && csrf
            ? { [csrf.headerName]: csrf.token }
            : {}),
        },
        body:
          data === undefined || data instanceof FormData
            ? data
            : JSON.stringify(data),
      });
    } catch {
      throw new ApiError(
        method === "GET" ? "NETWORK_ERROR" : "OUTCOME_UNKNOWN",
        method === "GET"
          ? "Unable to connect. Check the server and retry."
          : "Outcome unknown. Refresh the relevant records before trying again.",
        0,
      );
    }
    const apiVersion = response.headers.get("X-ECMS-Contract-Version");
    const [serverMajor, serverMinor] = (apiVersion ?? "")
      .split(".")
      .map(Number);
    const [major, minor] = contractVersion.split(".").map(Number);
    if (
      serverMajor !== major ||
      !Number.isFinite(serverMinor) ||
      (serverMinor ?? -1) < (minor ?? 0)
    ) {
      throw new ApiError(
        "INCOMPATIBLE_API",
        "This frontend is connected to an incompatible ECMS backend. Start the backend and frontend from the same checkout.",
        503,
      );
    }
    const date =
      response.headers.get("X-ECMS-Time") ?? response.headers.get("Date");
    if (date && !isNaN(Date.parse(date)))
      serverNow = new Date(date).toISOString();
    const body: unknown =
      response.status === 204 ? null : await response.json().catch(() => null);
    if (!response.ok) {
      if (response.status === 403) csrf = undefined;
      const e =
        body && typeof body === "object"
          ? (body as Record<string, unknown>)
          : {};
      const fieldErrors =
        e.fieldErrors && typeof e.fieldErrors === "object"
          ? Object.fromEntries(
              Object.entries(e.fieldErrors).filter(
                (entry): entry is [string, string[]] =>
                  Array.isArray(entry[1]) &&
                  entry[1].every((value) => typeof value === "string"),
              ),
            )
          : undefined;
      throw new ApiError(
        typeof e.code === "string" ? e.code : "HTTP_ERROR",
        typeof e.message === "string"
          ? e.message
          : "The server could not complete this request.",
        response.status,
        fieldErrors,
      );
    }
    if (body === null && response.status !== 204)
      throw new ApiError(
        "INVALID_RESPONSE",
        "The server returned an unreadable response.",
        502,
      );
    validateResponse(method, path, response.status, body);
    return normalize(body) as T;
  }
  const instantFields = new Set([
    "now",
    "startsAt",
    "endsAt",
    "registrationOpensAt",
    "registrationClosesAt",
    "cancellationDeadline",
    "publishedAt",
    "publicAt",
    "reservationOpensAt",
    "reservationClosesAt",
    "registeredAt",
    "reservedAt",
    "cancelledAt",
    "checkedInAt",
    "createdAt",
    "readAt",
  ]);
  function normalize(value: unknown, key = ""): unknown {
    if (
      typeof value === "string" &&
      instantFields.has(key) &&
      /^\d{4}-\d{2}-\d{2}T/.test(value) &&
      !isNaN(Date.parse(value))
    )
      return new Date(value).toISOString();
    if (Array.isArray(value)) return value.map((item) => normalize(item));
    if (!value || typeof value !== "object") return value;
    const result = Object.fromEntries(
      Object.entries(value).map(([k, v]) => [k, normalize(v, k)]),
    );
    if ("bio" in result && "name" in result) result.contactEmail ??= "";
    if ("attendeeId" in result) result.code ??= "";
    return result;
  }
  function writable(value: object, fields: readonly string[]) {
    return Object.fromEntries(
      fields
        .filter((key) => key in value)
        .map((key) => [key, (value as Record<string, unknown>)[key]]),
    );
  }
  async function all<T>(path: string): Promise<T[]> {
    const items: T[] = [];
    let page = 0;
    for (;;) {
      const result = await request<{ items: T[]; total: number }>(
        path + (path.includes("?") ? "&" : "?") + `page=${page++}&pageSize=100`,
      );
      if (!Array.isArray(result.items) || typeof result.total !== "number")
        throw new ApiError(
          "INVALID_RESPONSE",
          "The server list response is incomplete.",
          502,
        );
      items.push(...result.items);
      if (items.length >= result.total || result.items.length === 0)
        return items;
    }
  }
  async function read<K extends keyof Reads>(
    key: K,
    p: ReadParams = {},
  ): Promise<Reads[K]> {
    let result: unknown;
    switch (key) {
      case "me":
        try {
          result = await request("/auth/me");
        } catch (e) {
          if (e instanceof ApiError && e.status === 401) result = null;
          else throw e;
        }
        break;
      case "meta":
        result = { now: serverNow, generation: 0 };
        break;
      case "user":
        result = await request("/users/" + p.id);
        break;
      case "resource":
        result = await request("/" + p.kind + "/" + p.id);
        break;
      case "venueOptions":
        result = await all("/venues");
        break;
      case "organizerCalendar": {
        const range = new URLSearchParams({ from: p.from!, to: p.to! });
        result = await request("/organizer/calendar?" + range);
        break;
      }
      case "eventsPage": {
        const params = new URLSearchParams({
          page: String(p.page ?? 0),
          pageSize: String(p.pageSize ?? 9),
          sort: p.sort ?? "startsAt",
        });
        const keys =
          p.audience === "staff"
            ? (["q", "status", "type"] as const)
            : ([
                "q",
                "status",
                "type",
                "phase",
                "registration",
                "venue",
                "from",
                "to",
                "space",
              ] as const);
        for (const key of keys) {
          const value = p[key]?.trim();
          if (value) params.set(key, value);
        }
        const route =
          p.audience === "owner"
            ? "/organizer/events"
            : p.audience === "staff"
              ? "/operations/events"
              : p.audience === "subscribed"
                ? "/me/subscriptions"
                : "/events";
        result = await request(route + "?" + params);
        break;
      }
      case "registrationGroupsPage": {
        const params = new URLSearchParams({
          page: String(p.page ?? 0),
          pageSize: String(p.pageSize ?? 10),
        });
        result = await request(
          "/me/registrations/groups/" +
            (p.history ? "history" : "current") +
            "?" +
            params,
        );
        break;
      }
      case "inbox": {
        const params = new URLSearchParams();
        if (p.cursor) params.set("cursor", p.cursor);
        if (p.unread) params.set("unread", p.unread);
        result = await request("/me/notifications?" + params);
        break;
      }
      case "unreadNotices":
        result = await request("/me/notifications/unread-count");
        break;
      case "usersPage":
      case "resourcePage": {
        const params = new URLSearchParams({
          page: String(p.page ?? 0),
          pageSize: String(p.pageSize ?? 10),
        });
        for (const key of ["q", "role", "active", "unread", "sort"] as const) {
          const value = p[key]?.trim();
          if (value) params.set(key, value);
        }
        const route = key === "resourcePage" ? "/" + p.kind : "/users";
        result = await request(route + "?" + params);
        break;
      }
      case "users":
        result = await all("/users");
        break;
      case "resources": {
        const [venues, rooms, speakers] = await Promise.all([
          all<Resources["venues"][number]>("/venues"),
          all<Resources["rooms"][number]>("/rooms"),
          all<Resources["speakers"][number]>("/speakers"),
        ]);
        result = { venues, rooms, speakers };
        break;
      }
      case "events":
        result = await all("/events");
        break;
      case "owned":
        result = await all("/organizer/events");
        break;
      case "assigned":
        result = await all("/operations/events");
        break;
      case "event":
        result = await request("/events/" + p.id + "/agenda");
        break;
      case "operationEvent":
        result = await request("/operations/events/" + p.id);
        break;
      case "workspace":
        result = await request("/organizer/events/" + p.id);
        break;
      case "my":
        result = await request("/me/participation");
        break;
      case "participantPage": {
        const base = "/operations/events/" + p.id;
        const params = new URLSearchParams({
          page: String(p.page ?? 0),
          pageSize: String(p.pageSize ?? 10),
          sort: p.sort ?? "-registeredAt",
        });
        for (const key of ["q", "status", "attended"] as const)
          if (p[key]) params.set(key, p[key]!);
        type Row = Reads["participants"]["registrations"][number];
        if (!p.sessionId) {
          const page = await request<{ items: Row[]; total: number }>(
            base + "/registrations?" + params,
          );
          result = {
            total: page.total,
            items: page.items.map((r) => ({
              ...r,
              recordStatus: r.status,
              checkedIn: r.attendance,
            })),
          };
        } else {
          const bookings = await request<{
            items: Reads["participants"]["reservations"];
            total: number;
          }>(base + "/sessions/" + p.sessionId + "/reservations?" + params);
          const ids = [...new Set(bookings.items.map((x) => x.registrationId))];
          const parents = ids.length
            ? (
                await request<{ items: Row[] }>(
                  base +
                    "/registrations?" +
                    new URLSearchParams({
                      registrationIds: ids.join(","),
                      pageSize: String(ids.length),
                    }),
                )
              ).items
            : [];
          result = {
            total: bookings.total,
            items: bookings.items.map((b) => {
              const r = parents.find((x) => x.id === b.registrationId);
              if (!r)
                throw new ApiError(
                  "STALE_PAGE",
                  "Participants changed. Refresh the list.",
                  409,
                );
              return { ...r, recordStatus: b.status, checkedIn: b.attendance };
            }),
          };
        }
        break;
      }
      case "participants":
        result = await request("/operations/events/" + p.id + "/participants");
        break;
      case "waitlistCounts":
        result = await request("/organizer/events/" + p.id + "/waitlist");
        break;
      case "report":
        result = await request("/organizer/events/" + p.id + "/report");
        break;
    }
    return result as Reads[K];
  }
  async function command<K extends keyof Commands>(
    key: K,
    input: Commands[K],
  ): Promise<CommandResults[K]> {
    let path: string,
      method = "POST",
      body: unknown = input;
    switch (key) {
      case "login":
        path = "/auth/login";
        break;
      case "logout":
        path = "/auth/logout";
        body = undefined;
        break;
      case "updateProfile":
        path = "/auth/profile";
        method = "PATCH";
        break;
      case "saveUser": {
        const p = input as Commands["saveUser"];
        path = "/users" + (p.id ? "/" + p.id : "");
        method = p.id ? "PATCH" : "POST";
        body = writable(p.data, [
          "email",
          "displayName",
          "role",
          "active",
          ...(p.id ? [] : ["password"]),
        ]);
        break;
      }
      case "saveVenue":
      case "saveRoom":
      case "saveSpeaker": {
        const p = input as Commands["saveVenue"];
        const collection =
          key === "saveVenue"
            ? "venues"
            : key === "saveRoom"
              ? "rooms"
              : "speakers";
        path = "/" + collection + (p.id ? "/" + p.id : "");
        method = p.id ? "PATCH" : "POST";
        body = p.data;
        break;
      }
      case "saveEvent": {
        const p = input as Commands["saveEvent"];
        path = "/organizer/events" + (p.id ? "/" + p.id : "");
        method = p.id ? "PATCH" : "POST";
        body = writable(p.data, [
          "title",
          "description",
          "type",
          "timezone",
          "startsAt",
          "endsAt",
          "capacity",
          "registrationOpensAt",
          "registrationClosesAt",
          "cancellationDeadline",
        ]);
        break;
      }
      case "replaceCover": {
        const p = input as Commands["replaceCover"];
        path = "/organizer/events/" + p.eventId + "/cover";
        method = "PUT";
        const form = new FormData();
        form.set("image", p.image);
        body = form;
        break;
      }
      case "removeCover":
        path =
          "/organizer/events/" +
          (input as Commands["removeCover"]).eventId +
          "/cover";
        method = "DELETE";
        body = undefined;
        break;
      case "joinWaitlist":
      case "leaveWaitlist": {
        const p = input as Commands["joinWaitlist"];
        path =
          "/me/waitlist/events/" +
          p.eventId +
          (p.sessionId ? "/sessions/" + p.sessionId : "");
        method = key === "joinWaitlist" ? "PUT" : "DELETE";
        body = undefined;
        break;
      }
      case "lifecycle": {
        const p = input as Commands["lifecycle"];
        path = `/organizer/events/${p.id}/${p.action}`;
        body = undefined;
        break;
      }
      case "saveSession":
      case "schedule":
      case "speakers":
      case "cancelSession": {
        const p = input as Commands["saveSession"];
        path =
          `/organizer/events/${p.eventId}/sessions` + (p.id ? "/" + p.id : "");
        if (key === "saveSession") {
          method = p.id ? "PATCH" : "POST";
          body = writable(p.data, ["title", "description", "mode", "capacity"]);
        }
        if (key === "schedule") {
          path += "/schedule";
          method = "PUT";
          body = (input as Commands["schedule"]).data;
        }
        if (key === "speakers") {
          path += "/speakers";
          method = "PUT";
          body = { speakerIds: (input as Commands["speakers"]).speakerIds };
        }
        if (key === "cancelSession") {
          path += "/cancel";
          body = undefined;
        }
        break;
      }
      case "staff": {
        const p = input as Commands["staff"];
        path = `/organizer/events/${p.eventId}/staff`;
        method = "PUT";
        body = { staffIds: p.staffIds };
        break;
      }
      case "register":
        path = `/events/${(input as Commands["register"]).eventId}/registrations`;
        body = undefined;
        break;
      case "reserve": {
        const p = input as Commands["reserve"];
        path = `/events/${p.eventId}/sessions/${p.sessionId}/reservations`;
        body = undefined;
        break;
      }
      case "cancelRegistration":
        path = `/me/registrations/${(input as Commands["cancelRegistration"]).id}/cancel`;
        body = undefined;
        break;
      case "cancelReservation":
        path = `/me/reservations/${(input as Commands["cancelReservation"]).id}/cancel`;
        body = undefined;
        break;
      case "checkIn": {
        const p = input as Commands["checkIn"];
        path =
          `/operations/events/${p.eventId}` +
          (p.sessionId ? `/sessions/${p.sessionId}` : "") +
          "/check-ins";
        body = { code: p.code };
        break;
      }
      case "changeSubscription": {
        const p = input as Commands["changeSubscription"];
        return request(
          "/me/subscriptions/" + p.eventId,
          p.remove ? "DELETE" : "PUT",
        );
      }
      case "readNotices":
        return request("/me/notifications/read", "PATCH", input);
      case "readAllNotices":
        return request("/me/notifications/read-all", "PATCH");
      default:
        throw new ApiError(
          "UNSUPPORTED",
          "This operation is unavailable.",
          400,
        );
    }
    const result = await request<CommandResults[K]>(path, method, body);
    if (
      key === "login" ||
      key === "logout" ||
      (key === "updateProfile" &&
        (result as CommandResults["updateProfile"]).signInRequired)
    )
      csrf = undefined;
    return result;
  }
  return { read, command };
}
