import { Temporal } from "@js-temporal/polyfill";
export const defaultZone = "Asia/Ho_Chi_Minh";
export function localInput(instant: string | null, zone = defaultZone): string {
  if (!instant) return "";
  const p = new Intl.DateTimeFormat("sv-SE", {
    timeZone: zone,
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    hourCycle: "h23",
  }).format(new Date(instant));
  return p.replace(" ", "T");
}
export function toInstant(value: string, zone: string): string {
  if (!value) throw new Error("Enter a date and time.");
  const wall = Temporal.PlainDateTime.from(value);
  const early = wall.toZonedDateTime(zone, { disambiguation: "earlier" });
  const late = wall.toZonedDateTime(zone, { disambiguation: "later" });
  if (!early.toPlainDateTime().equals(wall))
    throw new Error("That local time does not exist in the event timezone.");
  if (early.epochMilliseconds !== late.epochMilliseconds)
    throw new Error(
      "That local time is ambiguous. Choose a time outside the daylight-saving overlap.",
    );
  return new Date(early.epochMilliseconds).toISOString();
}
export function timetableDays(start: string, end: string, zone: string) {
  const first = Temporal.Instant.from(start)
    .toZonedDateTimeISO(zone)
    .toPlainDate();
  const last = Temporal.Instant.from(end)
    .subtract({ nanoseconds: 1 })
    .toZonedDateTimeISO(zone)
    .toPlainDate();
  const days: string[] = [];
  for (
    let d = first;
    Temporal.PlainDate.compare(d, last) <= 0;
    d = d.add({ days: 1 })
  ) {
    if (d.toZonedDateTime(zone).toPlainDate().equals(d))
      days.push(d.toString());
  }
  return days;
}
export function dayBounds(date: string, zone: string) {
  const d = Temporal.PlainDate.from(date);
  return [
    d.toZonedDateTime(zone).epochMilliseconds,
    d.add({ days: 1 }).toZonedDateTime(zone).epochMilliseconds,
  ] as const;
}
export function clipSession(
  start: string,
  end: string,
  lower: number,
  upper: number,
) {
  const from = Math.max(Date.parse(start), lower),
    to = Math.min(Date.parse(end), upper);
  return from < to ? { from, to } : null;
}
export function date(instant: string, zone = defaultZone) {
  return new Intl.DateTimeFormat("en-GB", {
    timeZone: zone,
    day: "numeric",
    month: "short",
    year: "numeric",
  }).format(new Date(instant));
}
export function time(instant: string | null, zone = defaultZone) {
  return instant
    ? new Intl.DateTimeFormat("en-GB", {
        timeZone: zone,
        hour: "2-digit",
        minute: "2-digit",
        hourCycle: "h23",
      }).format(new Date(instant))
    : "Unscheduled";
}
export const overlap = (a: string, b: string, c: string, d: string) =>
  Date.parse(a) < Date.parse(d) && Date.parse(c) < Date.parse(b);
export const day = (instant: string, zone = defaultZone) =>
  localInput(instant, zone).slice(0, 10);
export const pretty = (value: string) =>
  value
    .toLowerCase()
    .replaceAll("_", " ")
    .replace(/^./, (c) => c.toUpperCase());
