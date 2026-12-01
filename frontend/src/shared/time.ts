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
  const guess = new Date(value + ":00Z").getTime();
  let timestamp = guess;
  for (let i = 0; i < 3; i++) {
    const rendered = new Date(
      localInput(new Date(timestamp).toISOString(), zone) + ":00Z",
    ).getTime();
    timestamp += guess - rendered;
  }
  const result = new Date(timestamp).toISOString();
  if (localInput(result, zone) !== value)
    throw new Error("That local time does not exist in the event timezone.");
  const alternatives = [-3600000, 3600000].some(
    (offset) =>
      localInput(new Date(timestamp + offset).toISOString(), zone) === value,
  );
  if (alternatives)
    throw new Error(
      "That local time is ambiguous. Choose a time outside the daylight-saving overlap.",
    );
  return result;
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
  a < d && c < b;
export const day = (instant: string, zone = defaultZone) =>
  localInput(instant, zone).slice(0, 10);
export const pretty = (value: string) =>
  value
    .toLowerCase()
    .replaceAll("_", " ")
    .replace(/^./, (c) => c.toUpperCase());
