import { useState } from "react";
import { Link } from "react-router-dom";
import { Ticket } from "lucide-react";
import { ApiError } from "../../api/contracts/types";
import type { Event, Session, Venue } from "../../api/contracts/types";
import type { CommandResults } from "../../api/contracts/api";
import { useAction, useRead } from "../../app/state";
import { Confirm, ErrorMessage, Modal } from "../../shared/ui";
import { date, time } from "../../shared/time";
import { RegistrationPass } from "./RegistrationPass";
import { WaitlistControl } from "./Waitlist";
import {
  confirmedEvents,
  EventScheduleWarning,
  overlappingEvents,
} from "./EventScheduleWarning";

export function EventParticipation({
  event,
  venues,
  confirmed,
}: {
  event: Event;
  venues: Venue[];
  confirmed?: number;
}) {
  const my = useRead("my"),
    meta = useRead("meta"),
    action = useAction("register", "");
  const [confirmation, setConfirmation] =
    useState<CommandResults["register"]>();
  const parent = my.data?.registrations.find(
    (r) => r.eventId === event.id && r.status === "CONFIRMED",
  );
  const joined = !!my.data?.waitlist?.some(
    (w) => w.eventId === event.id && !w.sessionId,
  );
  const now = meta.data?.now ?? "";
  const open =
    event.status === "PUBLISHED" &&
    event.registrationOpensAt <= now &&
    now < event.registrationClosesAt;
  const full = confirmed !== undefined && confirmed >= event.capacity;
  const justFilled =
    action.error instanceof ApiError && action.error.code === "EVENT_FULL";
  const conflicts = my.data
    ? overlappingEvents(event, confirmedEvents(my.data))
    : [];
  return (
    <>
      <div className="registration-strip">
        <div>
          <Ticket size={22} />
          <div>
            <strong>
              {parent
                ? "Your place is confirmed"
                : full
                  ? "Event is full"
                  : open
                    ? "Free event registration"
                    : "Registration closed"}
            </strong>
            {open && !parent && (
              <small>
                Registration closes{" "}
                {date(event.registrationClosesAt, event.timezone)} at{" "}
                {time(event.registrationClosesAt, event.timezone)}
              </small>
            )}
          </div>
        </div>
        {parent ? (
          <Link
            className="button primary"
            to={"/me/registrations/" + parent.id}
          >
            View registration code
          </Link>
        ) : (
          <div className="admission-controls">
            {!full && (
              <button
                className="button primary"
                disabled={!open || my.isPending || action.isPending}
                onClick={async () => {
                  const result = await action.run({ eventId: event.id });
                  if (result) setConfirmation(result);
                }}
              >
                {action.isPending
                  ? "Registering…"
                  : open
                    ? "Register for event"
                    : "Registration closed"}
              </button>
            )}
            {!my.isPending && (
              <WaitlistControl
                eventId={event.id}
                joined={joined}
                full={full || justFilled}
                eligible={open}
              />
            )}
          </div>
        )}
      </div>
      <ErrorMessage error={action.error ?? my.error} />
      {!confirmation && (parent || (open && !full && !justFilled)) && (
        <EventScheduleWarning event={event} conflicts={conflicts} />
      )}
      {confirmation && (
        <Modal
          title="Registration confirmed"
          close={() => setConfirmation(undefined)}
        >
          <EventScheduleWarning
            event={event}
            conflicts={confirmation.conflicts}
          />
          <RegistrationPass
            event={event}
            venues={venues}
            code={confirmation.code}
          />
          <div className="form-actions">
            <button
              className="button secondary"
              onClick={() => setConfirmation(undefined)}
            >
              Continue to programme
            </button>
            <Link
              className="button primary"
              to={"/me/registrations/" + confirmation.id}
            >
              View my pass
            </Link>
          </div>
        </Modal>
      )}
    </>
  );
}
export function SessionActions({
  session,
  event,
  confirmed,
}: {
  session: Session;
  event: Event;
  confirmed?: number;
}) {
  const my = useRead("my"),
    meta = useRead("meta"),
    reserve = useAction("reserve", "Session reserved"),
    cancel = useAction("cancelReservation", "Reservation cancelled");
  const parent = my.data?.registrations.find(
    (r) => r.eventId === event.id && r.status === "CONFIRMED",
  );
  const reservation = my.data?.reservations.find(
    (r) =>
      r.sessionId === session.id &&
      r.registrationId === parent?.id &&
      r.status === "CONFIRMED",
  );
  const joined = !!my.data?.waitlist?.some(
    (w) => w.eventId === event.id && w.sessionId === session.id,
  );
  const full = confirmed !== undefined && confirmed >= session.capacity;
  const justFilled =
    reserve.error instanceof ApiError && reserve.error.code === "SESSION_FULL";
  const now = meta.data?.now ?? "",
    publicSession = session.status === "SCHEDULED";
  const eligible =
    publicSession &&
    ["PUBLISHED", "ONGOING"].includes(event.status) &&
    !!session.startsAt &&
    now < session.startsAt &&
    !!session.reservationOpensAt &&
    session.reservationOpensAt <= now &&
    !!session.reservationClosesAt &&
    now < session.reservationClosesAt;
  return (
    <>
      <div className="session-actions">
        {!parent ? (
          <span className="muted small">
            Register for this event to{" "}
            {session.mode === "OPEN" ? "attend" : "reserve a place"}.
          </span>
        ) : (
          <>
            {session.mode === "OPEN" ? (
              <span className="open-access">
                Open access for registered attendees
              </span>
            ) : reservation ? (
              <>
                {reservation.attendance && (
                  <span className="reserved-label" role="status">
                    Checked in
                  </span>
                )}
                {!reservation.attendance &&
                  session.startsAt &&
                  now < session.startsAt && (
                    <Confirm
                      danger
                      pending={cancel.isPending}
                      label="Cancel reservation"
                      title="Release your session place?"
                      onConfirm={() => cancel.run({ id: reservation.id })}
                    >
                      Your event registration stays confirmed.
                    </Confirm>
                  )}
              </>
            ) : (
              <>
                {full && !joined && (
                  <span className="muted small">Session full</span>
                )}
                {!full && (
                  <button
                    className="button primary small-button"
                    disabled={!eligible || reserve.isPending}
                    onClick={() =>
                      void reserve.run({
                        eventId: event.id,
                        sessionId: session.id,
                      })
                    }
                  >
                    {reserve.isPending
                      ? "Reserving…"
                      : eligible
                        ? "Reserve session"
                        : session.reservationOpensAt &&
                            now < session.reservationOpensAt
                          ? "Reservations not yet open"
                          : "Reservations closed"}
                  </button>
                )}
                <WaitlistControl
                  eventId={event.id}
                  sessionId={session.id}
                  joined={joined}
                  eligible={eligible}
                  full={full || justFilled}
                />
              </>
            )}
          </>
        )}
      </div>
      <ErrorMessage error={reserve.error ?? cancel.error} />
    </>
  );
}
