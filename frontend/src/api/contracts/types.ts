export type Role = "ADMIN" | "ORGANIZER" | "STAFF" | "ATTENDEE";
export type EventStatus =
  | "DRAFT"
  | "PUBLISHED"
  | "ONGOING"
  | "COMPLETED"
  | "CANCELLED";
export type Mode = "OPEN" | "RESERVATION_REQUIRED";
export type Status = "CONFIRMED" | "CANCELLED";
export const roles: Role[] = ["ADMIN", "ORGANIZER", "STAFF", "ATTENDEE"];
export const eventTypes = [
  "CONFERENCE",
  "SEMINAR",
  "WORKSHOP",
  "SYMPOSIUM",
  "MEETING",
] as const;
export type EventType = (typeof eventTypes)[number];
export interface User {
  id: string;
  email: string;
  displayName: string;
  role: Role;
  active: boolean;
}
export interface UserInput {
  email: string;
  displayName: string;
  role: Role;
  active: boolean;
  password?: string;
}
export interface Venue {
  id: string;
  name: string;
  address: string;
  active: boolean;
}
export interface Room {
  id: string;
  name: string;
  venueId: string;
  capacity: number;
  active: boolean;
}
export interface Speaker {
  id: string;
  name: string;
  bio: string;
  contactEmail: string;
  active: boolean;
}
export interface EventInput {
  title: string;
  description: string;
  type: EventType;
  timezone: string;
  startsAt: string;
  endsAt: string;
  capacity: number;
  registrationOpensAt: string;
  registrationClosesAt: string;
  cancellationDeadline: string;
}
export interface Event extends EventInput {
  coverKey?: string | null;
  subscribed?: boolean | null;
  demoCover?: string;

  id: string;
  organizerId: string;
  status: EventStatus;
  publishedAt: string | null;
}
export interface SessionInput {
  title: string;
  description: string;
  mode: Mode;
  capacity: number;
}
export interface Session extends SessionInput {
  id: string;
  eventId: string;
  status: "DRAFT" | "SCHEDULED" | "CANCELLED";
  publicAt: string | null;
  roomId: string | null;
  startsAt: string | null;
  endsAt: string | null;
  reservationOpensAt: string | null;
  reservationClosesAt: string | null;
  speakerIds: string[];
}
export interface ScheduleInput {
  roomId: string;
  startsAt: string;
  endsAt: string;
  reservationOpensAt: string | null;
  reservationClosesAt: string | null;
}
export interface Attendance {
  checkedInAt: string;
  staffId: string;
}
export interface Registration {
  id: string;
  eventId: string;
  attendeeId: string;
  status: Status;
  code: string;
  registeredAt: string;
  cancelledAt: string | null;
  attendance: Attendance | null;
}
export interface Reservation {
  id: string;
  eventId: string;
  sessionId: string;
  registrationId: string;
  status: Status;
  reservedAt: string;
  cancelledAt: string | null;
  attendance: Attendance | null;
}
export interface Bookmark {
  registrationId: string;
  sessionId: string;
  eventId: string;
}
export interface Notice {
  id: string;
  userId: string;
  eventId: string;
  sessionId: string | null;
  type?: "EVENT_STARTED" | "EVENT_CANCELLED";
  title: string;
  message: string;
  createdAt: string;
  readAt: string | null;
}
export interface Counts {
  confirmed: number;
  cancelled: number;
  checkedIn: number;
  rate: number | null;
}
export interface Report extends Counts {
  eventId: string;
  sessions: ({ session: Session; capacity: number } & (
    | { mode: "OPEN"; counts: null }
    | { mode: "RESERVATION_REQUIRED"; counts: Counts }
  ))[];
}
export interface CalendarEntry {
  eventId: string;
  sessionId: string | null;
  eventTitle: string;
  title: string;
  status: string;
  startsAt: string;
  endsAt: string;
  timezone: string;
  venue: string | null;
  room: string | null;
}
export interface EventSummary {
  event: Event;
  venues: string[];
  confirmed: number;
}
export interface AgendaData {
  sessions: Session[];
  rooms: Room[];
  venues: Venue[];
  speakers: Speaker[];
  counts: Record<string, number>;
}
export interface EventData extends AgendaData {
  event: Event;
  confirmed?: number;
}
export interface Workspace extends EventData {
  staff: User[];
  eligibleStaff: User[];
  confirmed: number;
}
export interface WaitlistEntry {
  eventId: string;
  sessionId: string | null;
  eventTitle: string;
  sessionTitle: string | null;
  joinedAt: string;
  startsAt?: string;
  endsAt?: string;
  timezone?: string;
  venue?: string | null;
  type?: Event["type"];
  coverKey?: string | null;
}
export interface WaitlistCount {
  sessionId: string | null;
  count: number;
}
export type EventScheduleConflict = Pick<
  Event,
  "id" | "title" | "startsAt" | "endsAt" | "timezone"
>;
export interface MyData {
  waitlist?: WaitlistEntry[];

  registrations: Registration[];
  reservations: Reservation[];
  bookmarks: Bookmark[];
  events: Event[];
  sessions: Session[];
  rooms: Room[];
  venues: Venue[];
  speakers: Speaker[];
}
export interface Participants {
  registrations: (Registration & { displayName: string; email: string })[];
  reservations: Reservation[];
  sessions: Session[];
}
export interface Resources {
  venues: Venue[];
  rooms: Room[];
  speakers: Speaker[];
}
export interface CheckInResult {
  outcome: "RECORDED" | "EXISTING";
  checkedInAt: string;
  displayName: string;
  registrationId: string;
  reservationId?: string;
}
export interface Meta {
  now: string;
  generation: number;
}
export class ApiError extends Error {
  constructor(
    public code: string,
    message: string,
    public status = 409,
    public fieldErrors?: Record<string, string[]>,
  ) {
    super(message);
  }
}

export type InboxItem = Omit<Notice, "userId" | "sessionId"> & {
  type:
    | "EVENT_REMINDER_3D"
    | "EVENT_REMINDER_1D"
    | "EVENT_STARTED"
    | "EVENT_CANCELLED";
};
export interface Inbox {
  items: InboxItem[];
  nextCursor: string | null;
  hasMore: boolean;
  unreadCount: number;
}
export interface RegistrationGroup {
  id: string;
  title: string;
  timezone: string;
  startsAt: string;
  type: Event["type"];
  coverKey: string | null;
  venues: string[];
  registrations: (Pick<
    Registration,
    "id" | "status" | "registeredAt" | "cancelledAt"
  > & { attended: boolean })[];
  reservations: (Pick<
    Reservation,
    "id" | "registrationId" | "sessionId" | "status"
  > & {
    title: string;
    room: string | null;
    startsAt: string | null;
    endsAt: string | null;
    attended: boolean;
  })[];
}
