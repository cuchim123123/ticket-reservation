import type {
  User,
  Event,
  Session,
  Registration,
  Reservation,
  Venue,
  Room,
  Speaker,
  Bookmark,
  Notice,
  Meta,
} from "../contracts/types";
export interface State {
  meta: Meta;
  sequence: number;
  users: (User & { password: string })[];
  events: Event[];
  sessions: Session[];
  registrations: Registration[];
  reservations: Reservation[];
  venues: Venue[];
  rooms: Room[];
  speakers: Speaker[];
  bookmarks: Bookmark[];
  notices: Notice[];
  assignments: { eventId: string; userId: string }[];
  waitlist?: {
    eventId: string;
    sessionId?: string;
    attendeeId: string;
    joinedAt: string;
  }[];
}
export const uid = (n: number) =>
  `00000000-0000-4000-8000-${String(n).padStart(12, "0")}`;
export const at = (day: number, hour: number, minute = 0) =>
  new Date(Date.UTC(2026, 11, day, hour - 7, minute)).toISOString();
export const demoPassword = "EcmsDemo-26!";
export const demoAccounts = [
  {
    email: "lan@example.test",
    label: "Organizer",
    name: "Lan Nguyen",
    role: "ORGANIZER",
  },
  {
    email: "mai@example.test",
    label: "Attendee",
    name: "Mai Tran",
    role: "ATTENDEE",
  },
  {
    email: "desk@example.test",
    label: "Event staff",
    name: "Huy Pham",
    role: "STAFF",
  },
  {
    email: "admin@example.test",
    label: "Administrator",
    name: "An Le",
    role: "ADMIN",
  },
] as const;
export function seed(generation = 1): State {
  const users: State["users"] = [
    [1, "admin", "An Le", "ADMIN"],
    [2, "lan", "Lan Nguyen", "ORGANIZER"],
    [3, "minh", "Minh Le", "ORGANIZER"],
    [4, "desk", "Huy Pham", "STAFF"],
    [5, "relief", "Thao Vo", "STAFF"],
    [6, "mai", "Mai Tran", "ATTENDEE"],
    [7, "bao", "Bao Pham", "ATTENDEE"],
    [8, "anh", "Anh Do", "ATTENDEE"],
  ].map(([id, email, displayName, role]) => ({
    id: uid(Number(id)),
    email: email + "@example.test",
    displayName: String(displayName),
    role: role as User["role"],
    active: true,
    password: demoPassword,
  }));
  const event = (
    n: number,
    title: string,
    d: number,
    status: Event["status"],
    capacity: number,
    owner = 2,
  ): Event => ({
    id: uid(n),
    organizerId: uid(owner),
    title,
    description:
      "A day of thoughtful conversations, practical workshops and shared ideas.",
    type: "CONFERENCE",
    timezone: "Asia/Ho_Chi_Minh",
    startsAt: at(d, 9),
    endsAt: at(d, 16),
    registrationOpensAt: at(d - 4, 9),
    registrationClosesAt: at(d, 8),
    cancellationDeadline: at(d, 8, 30),
    capacity,
    status,
    publishedAt: status === "DRAFT" ? null : at(d - 5, 9),
  });
  const session = (
    n: number,
    eventId: number,
    title: string,
    d: number,
    h: number,
    m: number,
    endH: number,
    endM: number,
    room: number | null,
    mode: Session["mode"],
    capacity: number,
    speakers: number[] = [],
  ): Session => ({
    id: uid(n),
    eventId: uid(eventId),
    title,
    description:
      "An interactive session with space for questions and practical exploration.",
    status: room ? "SCHEDULED" : "DRAFT",
    mode,
    capacity,
    roomId: room ? uid(room) : null,
    startsAt: room ? at(d, h, m) : null,
    endsAt: room ? at(d, endH, endM) : null,
    speakerIds: speakers.map(uid),
    reservationOpensAt: mode === "OPEN" || !room ? null : at(d - 4, 9),
    reservationClosesAt: mode === "OPEN" || !room ? null : at(d, h, m),
    publicAt:
      eventId === 102 || eventId === 104 || eventId === 105
        ? at(d - 5, 9)
        : null,
  });
  const reg = (
    n: number,
    eventId: number,
    userId: number,
    cancelled = false,
  ): Registration => ({
    id: uid(n),
    eventId: uid(eventId),
    attendeeId: uid(userId),
    code: `EC-${n}-K7M`,
    status: cancelled ? "CANCELLED" : "CONFIRMED",
    registeredAt: at(-2, 10),
    cancelledAt: cancelled ? at(-1, 10) : null,
    attendance: null,
  });
  const live = event(102, "Design Practice Day", 1, "ONGOING", 40);
  live.endsAt = at(1, 15);
  const past = event(104, "Research Roundtable", -2, "COMPLETED", 20);
  const cancelled = event(105, "Product Thinking Meetup", 5, "CANCELLED", 30);
  const ready = event(106, "Facilitator Exchange", 1, "PUBLISHED", 16);
  ready.type = "WORKSHOP";
  ready.endsAt = at(1, 12);
  const missed = event(107, "Methods Retrospective", 0, "PUBLISHED", 20);
  missed.type = "SEMINAR";
  const regs = [
    reg(301, 102, 6),
    reg(302, 102, 7),
    reg(303, 102, 8),
    reg(304, 102, 7, true),
    reg(305, 105, 6, true),
  ];
  regs[1]!.attendance = { checkedInAt: at(1, 9, 15), staffId: uid(4) };
  return {
    meta: { now: at(1, 10, 10), generation },
    sequence: 1000,
    users,
    events: [
      event(101, "Community Data Forum", 3, "DRAFT", 2),
      live,
      event(103, "Partner Working Session", 3, "DRAFT", 12, 3),
      past,
      cancelled,
      ready,
      missed,
    ],
    venues: [
      {
        id: uid(11),
        name: "Riverside",
        address: "18 Nguyen Hue, Ho Chi Minh City",
        active: true,
      },
      {
        id: uid(12),
        name: "Annex",
        address: "42 Le Loi, Ho Chi Minh City",
        active: true,
      },
    ],
    rooms: [
      {
        id: uid(21),
        venueId: uid(11),
        name: "Main Hall",
        capacity: 80,
        active: true,
      },
      {
        id: uid(22),
        venueId: uid(11),
        name: "Lab B",
        capacity: 24,
        active: true,
      },
      {
        id: uid(23),
        venueId: uid(12),
        name: "Studio C",
        capacity: 16,
        active: true,
      },
    ],
    speakers: [
      {
        id: uid(31),
        name: "Linh Nguyen",
        bio: "Data practitioner and educator.",
        contactEmail: "linh@example.test",
        active: true,
      },
      {
        id: uid(32),
        name: "Quang Tran",
        bio: "Researcher in participatory design.",
        contactEmail: "quang@example.test",
        active: true,
      },
    ],
    sessions: [
      session(
        210,
        104,
        "Research perspectives",
        -2,
        9,
        0,
        10,
        0,
        21,
        "OPEN",
        20,
        [31],
      ),
      {
        ...session(
          211,
          105,
          "Product conversation",
          5,
          9,
          0,
          10,
          0,
          23,
          "OPEN",
          16,
        ),
        status: "CANCELLED",
      },
      {
        ...session(
          208,
          106,
          "Facilitation circle",
          1,
          9,
          0,
          12,
          0,
          23,
          "OPEN",
          16,
        ),
        publicAt: at(-4, 9),
      },
      {
        ...session(
          209,
          107,
          "Methods in review",
          0,
          9,
          0,
          10,
          0,
          21,
          "OPEN",
          20,
        ),
        publicAt: at(-5, 9),
      },
      session(201, 101, "Opening forum", 3, 9, 0, 10, 0, 21, "OPEN", 60),
      session(
        202,
        101,
        "Data Studio",
        3,
        10,
        15,
        11,
        15,
        23,
        "RESERVATION_REQUIRED",
        2,
        [32],
      ),
      session(
        203,
        101,
        "SQL Lab",
        3,
        10,
        0,
        11,
        0,
        null,
        "RESERVATION_REQUIRED",
        1,
      ),
      session(
        204,
        102,
        "Opening perspectives",
        1,
        9,
        0,
        10,
        0,
        21,
        "OPEN",
        40,
        [31],
      ),
      session(
        205,
        102,
        "Design Review",
        1,
        10,
        30,
        11,
        30,
        22,
        "RESERVATION_REQUIRED",
        2,
        [32],
      ),
      session(206, 102, "Ideas in practice", 1, 13, 0, 14, 30, 21, "OPEN", 40, [
        31,
      ]),
      session(207, 103, "Partner briefing", 3, 9, 30, 10, 0, 22, "OPEN", 12),
    ],
    registrations: regs,
    reservations: [6, 7].map((_, i) => ({
      id: uid(401 + i),
      eventId: uid(102),
      sessionId: uid(205),
      registrationId: uid(301 + i),
      status: "CONFIRMED",
      reservedAt: at(-1, 11),
      cancelledAt: null,
      attendance: null,
    })),
    assignments: [{ eventId: uid(102), userId: uid(4) }],
    bookmarks: [],
    notices: [
      {
        id: uid(501),
        userId: uid(6),
        eventId: uid(102),
        sessionId: null,
        title: "You’re registered",
        message:
          "Your place at Design Practice Day is confirmed. Your registration code is ready.",
        createdAt: at(-2, 10),
        readAt: null,
      },
    ],
  };
}
