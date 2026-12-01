import { afterEach, describe, expect, it, vi } from "vitest";
import { createHttpApi } from "../../src/api/http/adapter";
afterEach(() => vi.unstubAllGlobals());
const response = (data: unknown, status = 200) =>
  new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json" },
  });
describe("HTTP adapter boundary", () => {
  it("bootstraps CSRF, uses cookies and sends no client actor", async () => {
    const fetch = vi
      .fn()
      .mockResolvedValueOnce(
        response({ token: "csrf-test", headerName: "X-CSRF-TOKEN" }),
      )
      .mockResolvedValueOnce(response({ id: "registration-1" }));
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
      .mockResolvedValueOnce(response({ items: [{ id: "a" }], total: 2 }))
      .mockResolvedValueOnce(response({ items: [{ id: "b" }], total: 2 }));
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
});
