import { afterEach, describe, expect, it, vi } from "vitest";
import { createHttpApi } from "../../src/api/http/adapter";
import openapi from "../../../docs/06-implementation/openapi.json";
afterEach(() => vi.unstubAllGlobals());
const response = (data: unknown, status = 200) =>
  new Response(JSON.stringify(data), {
    status,
    headers: {
      "Content-Type": "application/json",
      "X-ECMS-Contract-Version": openapi.info.version,
    },
  });
const user = {
  id: "00000000-0000-4000-8000-000000000001",
  displayName: "Test",
  email: "test@example.test",
  role: "STAFF",
  active: true,
};
describe("HTTP adapter boundary", () => {
  it("bootstraps CSRF, uses cookies and sends no client actor", async () => {
    const fetch = vi
      .fn()
      .mockResolvedValueOnce(
        response({ token: "csrf-test", headerName: "X-CSRF-TOKEN" }),
      )
      .mockResolvedValueOnce(
        response(
          {
            id: "00000000-0000-4000-8000-000000000001",
            code: "ABC",
            conflicts: [],
          },
          201,
        ),
      );
    vi.stubGlobal("fetch", fetch);
    await createHttpApi().command("register", { eventId: "event-1" });
    expect(fetch.mock.calls[0]?.[0]).toBe("/api/v1/auth/csrf");
    expect(fetch.mock.calls[1]).toMatchObject([
      "/api/v1/events/event-1/registrations",
      {
        method: "POST",
        credentials: "same-origin",
        headers: { "X-CSRF-TOKEN": "csrf-test" },
      },
    ]);
    expect(fetch.mock.calls[1]?.[1].body).toBeUndefined();
  });
  it("fetches bounded pages and never substitutes mock data on failure", async () => {
    const fetch = vi
      .fn()
      .mockResolvedValueOnce(
        response({ items: [user], total: 2, page: 0, pageSize: 100 }),
      )
      .mockResolvedValueOnce(
        response({ items: [user], total: 2, page: 1, pageSize: 100 }),
      );
    vi.stubGlobal("fetch", fetch);
    expect(await createHttpApi().read("users")).toHaveLength(2);
    expect(fetch.mock.calls[1]?.[0]).toContain("page=1&pageSize=100");
    fetch.mockRejectedValueOnce(new TypeError("offline"));
    await expect(createHttpApi().read("events")).rejects.toMatchObject({
      code: "NETWORK_ERROR",
    });
  });
  it("surfaces domain errors and ambiguous writes without replaying", async () => {
    const fetch = vi
      .fn()
      .mockResolvedValueOnce(
        response({ token: "t", headerName: "X-CSRF-TOKEN" }),
      )
      .mockResolvedValueOnce(
        response(
          { code: "SESSION_FULL", message: "All places are reserved." },
          409,
        ),
      );
    vi.stubGlobal("fetch", fetch);
    const api = createHttpApi();
    await expect(
      api.command("reserve", { eventId: "e", sessionId: "s" }),
    ).rejects.toMatchObject({ code: "SESSION_FULL", status: 409 });
    fetch.mockRejectedValueOnce(new TypeError("response lost"));
    await expect(
      api.command("reserve", { eventId: "e", sessionId: "s" }),
    ).rejects.toMatchObject({ code: "OUTCOME_UNKNOWN" });
    expect(fetch).toHaveBeenCalledTimes(3);
  });
  it("rejects a successful response whose nested DTO is malformed", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn().mockResolvedValue(
        response({
          items: [{ ...user, active: "yes" }],
          page: 0,
          pageSize: 10,
          total: 1,
        }),
      ),
    );
    await expect(
      createHttpApi().read("usersPage", { page: 0, pageSize: 10 }),
    ).rejects.toMatchObject({ code: "INVALID_RESPONSE", status: 502 });
  });
  it("reports an incompatible running backend before sending newer commands", async () => {
    const fetch = vi
      .fn()
      .mockResolvedValue(new Response(JSON.stringify(user), { status: 200 }));
    vi.stubGlobal("fetch", fetch);
    await expect(createHttpApi().read("me")).rejects.toMatchObject({
      code: "INCOMPATIBLE_API",
      status: 503,
    });
    expect(fetch).toHaveBeenCalledTimes(1);
  });
});
