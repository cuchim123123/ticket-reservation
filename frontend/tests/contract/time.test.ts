import { describe, expect, it } from "vitest";
import {
  clipSession,
  dayBounds,
  timetableDays,
  toInstant,
} from "../../src/shared/time";
describe("local session intervals", () => {
  it("clips both sides of a multi-day session and excludes the midnight end", () => {
    const start = "2026-03-07T18:00:00Z",
      end = "2026-03-09T04:00:00Z",
      zone = "America/New_York";
    expect(timetableDays(start, end, zone)).toEqual([
      "2026-03-07",
      "2026-03-08",
    ]);
    const [from, to] = dayBounds("2026-03-08", zone);
    expect(clipSession(start, end, from, to)).toEqual({ from, to });
    expect(to - from).toBe(23 * 3600000);
    expect(clipSession(start, end, to, to + 86400000)).toBeNull();
  });
  it("handles half-hour folds and gaps", () => {
    expect(() => toInstant("2026-04-05T01:45", "Australia/Lord_Howe")).toThrow(
      /ambiguous/,
    );
    expect(() => toInstant("2026-10-04T02:15", "Australia/Lord_Howe")).toThrow(
      /does not exist/,
    );
    expect(toInstant("2026-10-04T02:45", "Australia/Lord_Howe")).toBe(
      "2026-10-03T15:45:00.000Z",
    );
  });
});
