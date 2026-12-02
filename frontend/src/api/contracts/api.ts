import type {
  User,
  UserInput,
  Resources,
  Venue,
  Room,
  Speaker,
  EventInput,
  SessionInput,
  ScheduleInput,
  EventSummary,
  EventScheduleConflict,
  EventData,
  Workspace,
  MyData,
  Participants,
  Report,
  Inbox,
  RegistrationGroup,
  CheckInResult,
  WaitlistCount,
  CalendarEntry,
  Meta,
} from "./types";
export interface Reads {
  me: User | null;
  organizerCalendar: { entries: CalendarEntry[] };
  meta: Meta;
  users: User[];
  usersPage: { items: User[]; total: number };
  user: User | null;
  eventsPage: { items: EventSummary[]; total: number };
  inbox: Inbox;
  unreadNotices: { unreadCount: number };
  registrationGroupsPage: { items: RegistrationGroup[]; total: number };
  resourcePage: { items: (Venue | Room | Speaker)[]; total: number };
  resource: Venue | Room | Speaker | null;
  venueOptions: Venue[];
  resources: Resources;
  events: EventSummary[];
  owned: EventSummary[];
  assigned: EventSummary[];
  event: EventData;
  operationEvent: EventData;
  workspace: Workspace;
  my: MyData;
  participants: Participants;
  participantPage: {
    items: (Participants["registrations"][number] & {
      recordStatus: string;
      checkedIn: Participants["registrations"][number]["attendance"];
    })[];
    total: number;
  };
  report: Report;
  waitlistCounts: { entries: WaitlistCount[] };
}
export interface ReadParams {
  phase?: string;
  registration?: string;
  venue?: string;
  from?: string;
  to?: string;
  space?: string;
  audience?: "public" | "subscribed" | "owner" | "staff";
  cursor?: string;
  history?: boolean;
  kind?: keyof Resources;
  type?: string;
  role?: string;
  active?: string;
  unread?: string;
  id?: string;
  page?: number;
  pageSize?: number;
  q?: string;
  status?: string;
  attended?: string;
  sessionId?: string;
  sort?: string;
}
export interface Commands {
  login: { email: string; password: string };
  updateProfile: {
    displayName: string;
    email: string;
    currentPassword?: string;
  };
  logout: Record<string, never>;
  saveUser: { id?: string; data: UserInput };
  saveVenue: { id?: string; data: Omit<Venue, "id"> };
  saveRoom: { id?: string; data: Omit<Room, "id"> };
  saveSpeaker: { id?: string; data: Omit<Speaker, "id"> };
  saveEvent: { id?: string; data: EventInput };
  replaceCover: { eventId: string; image: File };
  removeCover: { eventId: string };
  joinWaitlist: { eventId: string; sessionId?: string };
  leaveWaitlist: { eventId: string; sessionId?: string };
  lifecycle: {
    id: string;
    action: "publish" | "start" | "complete" | "cancel";
  };
  saveSession: { eventId: string; id?: string; data: SessionInput };
  schedule: { eventId: string; id: string; data: ScheduleInput };
  speakers: { eventId: string; id: string; speakerIds: string[] };
  cancelSession: { eventId: string; id: string };
  staff: { eventId: string; staffIds: string[] };
  register: { eventId: string };
  reserve: { eventId: string; sessionId: string };
  cancelRegistration: { id: string };
  cancelReservation: { id: string };
  checkIn: { eventId: string; sessionId?: string; code: string };
  changeSubscription: { eventId: string; remove: boolean };
  readNotices: { ids: string[] };
  readAllNotices: Record<string, never>;
}
export interface CommandResults {
  login: User;
  updateProfile: { signInRequired: boolean };
  logout: null;
  saveUser: { id: string };
  saveVenue: { id: string };
  saveRoom: { id: string };
  saveSpeaker: { id: string };
  saveEvent: { id: string };
  replaceCover: null;
  removeCover: null;
  joinWaitlist: null;
  leaveWaitlist: null;
  lifecycle: { id: string };
  saveSession: { id: string };
  schedule: { id: string };
  speakers: { id: string };
  cancelSession: { id: string };
  staff: { id: string };
  register: { id: string; code: string; conflicts: EventScheduleConflict[] };
  reserve: { id: string };
  cancelRegistration: { id: string };
  cancelReservation: { id: string };
  checkIn: CheckInResult;
  changeSubscription: null;
  readNotices: null;
  readAllNotices: null;
}
export interface Api {
  read<K extends keyof Reads>(key: K, params?: ReadParams): Promise<Reads[K]>;
  command<K extends keyof Commands>(
    key: K,
    input: Commands[K],
  ): Promise<CommandResults[K]>;
}
