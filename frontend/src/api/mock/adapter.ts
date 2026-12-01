import type {
  Api,
  Commands,
  CommandResults,
  Reads,
  ReadParams,
} from "../contracts/api";
import { ApiError, type User } from "../contracts/types";
import { transaction, resetStore } from "./storage";
import type { State } from "./seed";
import { query } from "./queries";
import {
  ensure,
  find,
  publicUser,
  cancelSession,
  owner,
  editable,
  futureSession,
  notifyEvent,
} from "./rules";
import * as management from "./management";
import * as participation from "./participation";
import { changeWaitlist } from "./waitlist";
export interface SessionPort {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
  removeItem(key: string): void;
}
export function createMockApi(
  storage: SessionPort,
  changed: () => void = () => {},
): Api {
  let session = storage.getItem("ecms-session");
  function current(s: State): User | null {
    if (!session) return null;
    const [id, generation] = session.split(":");
    const user = s.users.find((u) => u.id === id && u.active);
    if (!user || Number(generation) !== s.meta.generation) {
      session = null;
      storage.removeItem("ecms-session");
      return null;
    }
    return publicUser(user);
  }
  async function read<K extends keyof Reads>(key: K, params: ReadParams = {}) {
    return transaction((s) => {
      const user = current(s);
      if (
        key !== "me" &&
        key !== "events" &&
        !(
          key === "eventsPage" &&
          (!params.audience || params.audience === "public")
        ) &&
        key !== "event" &&
        key !== "meta" &&
        !user
      )
        throw new ApiError(
          "UNAUTHENTICATED",
          "Your session has expired. Sign in again.",
          401,
        );
      return query(s, user, key, params);
    }, false);
  }
  async function command<K extends keyof Commands>(
    key: K,
    input: Commands[K],
  ): Promise<CommandResults[K]> {
    let demoCover: string | undefined;
    if (key === "replaceCover") {
      const image = (input as Commands["replaceCover"]).image;
      demoCover = await new Promise<string>((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => resolve(String(reader.result));
        reader.onerror = () =>
          reject(
            new ApiError("INVALID_INPUT", "Could not read this image.", 422),
          );
        reader.readAsDataURL(image);
      });
    }
    const result = await transaction((s) => {
      const user = current(s);
      let value: CommandResults[keyof CommandResults];
      switch (key) {
        case "login": {
          const p = input as Commands["login"];
          const account = s.users.find(
            (u) =>
              u.email === p.email.trim().toLowerCase() &&
              u.password === p.password &&
              u.active,
          );
          ensure(
            account,
            "BAD_CREDENTIALS",
            "Email or password is incorrect, or this account is inactive.",
            401,
          );
          session = account.id + ":" + s.meta.generation;
          storage.setItem("ecms-session", session);
          value = publicUser(account);
          break;
        }
        case "logout":
          session = null;
          storage.removeItem("ecms-session");
          value = null;
          break;
        case "updateProfile": {
          ensure(user, "UNAUTHENTICATED", "Sign in to continue.", 401);
          const inputData = input as Commands["updateProfile"];
          const account = find(s.users, user.id);
          const email = inputData.email.trim().toLowerCase();
          const name = inputData.displayName.trim();
          const signInRequired = email !== account.email;
          ensure(
            name && /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email),
            "INVALID_INPUT",
            "Enter a name and valid email.",
            422,
          );
          ensure(
            !signInRequired || inputData.currentPassword === account.password,
            "INVALID_CURRENT_PASSWORD",
            "Enter your current password to change your email.",
          );
          ensure(
            !s.users.some((a) => a.id !== account.id && a.email === email),
            "DUPLICATE_EMAIL",
            "That email address is already in use.",
          );
          account.email = email;
          account.displayName = name;
          if (signInRequired) {
            session = null;
            storage.removeItem("ecms-session");
          }
          value = { signInRequired };
          break;
        }
        case "saveUser": {
          const p = input as Commands["saveUser"];
          value = management.saveUser(s, user, p.id, p.data);
          break;
        }
        case "saveVenue": {
          const p = input as Commands["saveVenue"];
          value = management.saveResource(s, user, "venues", p.id, p.data);
          break;
        }
        case "saveRoom": {
          const p = input as Commands["saveRoom"];
          value = management.saveResource(s, user, "rooms", p.id, p.data);
          break;
        }
        case "saveSpeaker": {
          const p = input as Commands["saveSpeaker"];
          value = management.saveResource(s, user, "speakers", p.id, p.data);
          break;
        }
        case "saveEvent": {
          const p = input as Commands["saveEvent"];
          value = management.saveEvent(s, user, p.id, p.data);
          break;
        }
        case "replaceCover":
        case "removeCover": {
          const p = input as Commands["removeCover"];
          const event = owner(s, user, p.eventId);
          editable(event, s.meta.now);
          event.demoCover = demoCover;
          value = null;
          break;
        }
        case "joinWaitlist":
        case "leaveWaitlist": {
          const p = input as Commands["joinWaitlist"];
          changeWaitlist(
            s,
            user,
            p.eventId,
            p.sessionId,
            key === "joinWaitlist",
          );
          value = null;
          break;
        }
        case "lifecycle": {
          const p = input as Commands["lifecycle"];
          value = management.lifecycle(s, user, p.id, p.action);
          break;
        }
        case "saveSession": {
          const p = input as Commands["saveSession"];
          value = management.saveSession(s, user, p.eventId, p.id, p.data);
          break;
        }
        case "schedule": {
          const p = input as Commands["schedule"];
          value = management.schedule(s, user, p.eventId, p.id, p.data);
          break;
        }
        case "speakers": {
          const p = input as Commands["speakers"];
          value = management.speakers(s, user, p.eventId, p.id, p.speakerIds);
          break;
        }
        case "staff": {
          const p = input as Commands["staff"];
          value = management.assignStaff(s, user, p.eventId, p.staffIds);
          break;
        }
        case "cancelSession": {
          const p = input as Commands["cancelSession"],
            e = owner(s, user, p.eventId),
            x = find(s.sessions, p.id);
          ensure(x.eventId === e.id, "NOT_FOUND", "Session unavailable.", 404);
          editable(e, s.meta.now);
          futureSession(x, s.meta.now);
          if (x.publicAt)
            notifyEvent(
              s,
              e,
              "Session cancelled",
              `${x.title} is cancelled. Related reservations are cancelled.`,
              x.id,
            );
          cancelSession(s, x);
          value = { id: x.id };
          break;
        }
        case "register":
          value = participation.register(
            s,
            user,
            (input as Commands["register"]).eventId,
          );
          break;
        case "reserve": {
          const p = input as Commands["reserve"];
          value = participation.reserve(s, user, p.eventId, p.sessionId);
          break;
        }
        case "cancelRegistration":
          value = participation.cancelRegistration(
            s,
            user,
            (input as Commands["cancelRegistration"]).id,
          );
          break;
        case "cancelReservation":
          value = participation.cancelReservation(
            s,
            user,
            (input as Commands["cancelReservation"]).id,
          );
          break;
        case "bookmark": {
          const p = input as Commands["bookmark"];
          value = participation.bookmark(
            s,
            user,
            p.registrationId,
            p.sessionId,
            p.remove,
          );
          break;
        }
        case "checkIn": {
          const p = input as Commands["checkIn"];
          value = participation.checkIn(
            s,
            user,
            p.eventId,
            p.sessionId,
            p.code,
          );
          break;
        }
        case "readNotice": {
          ensure(
            user?.role === "ATTENDEE",
            "FORBIDDEN",
            "Sign in as an attendee.",
            403,
          );
          const n = find(s.notices, (input as Commands["readNotice"]).id);
          ensure(
            n.userId === user.id,
            "NOT_FOUND",
            "Notification unavailable.",
            404,
          );
          n.readAt ??= s.meta.now;
          value = { id: n.id };
          break;
        }
        default:
          throw new Error("Unknown command");
      }
      return structuredClone(value) as CommandResults[K];
    });
    changed();
    return result;
  }
  return { read, command };
}
export async function resetDemo() {
  await resetStore();
}
