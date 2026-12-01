import { Link } from "react-router-dom";
import { Bookmark, Ticket } from "lucide-react";
import type { Event, Session } from "../../api/contracts/types";
import { useAction, useRead } from "../../app/state";
import { Confirm, ErrorMessage } from "../../shared/ui";
import { date, time } from "../../shared/time";
export function EventParticipation({ event }: { event: Event }) {
  const my = useRead("my"),
    meta = useRead("meta"),
    action = useAction("register", "Your place is confirmed");
  const parent = my.data?.registrations.find(
      (r) => r.eventId === event.id && r.status === "CONFIRMED",
    ),
    now = meta.data?.now ?? "";
  const open =
    event.status === "PUBLISHED" &&
    event.registrationOpensAt <= now &&
    now < event.registrationClosesAt;
  return (
    <>
      <div className="registration-strip">
        <div>
          <Ticket size={22} />
          <div>
            <strong>
              {parent ? "Your place is confirmed" : "Free event registration"}
            </strong>
            <small>
              {parent
                ? "Your code and session reservations are in My registrations."
                : open
                  ? "Register for the event, then reserve individual workshops."
                  : "Registration closes " +
                    date(event.registrationClosesAt, event.timezone) +
                    " at " +
                    time(event.registrationClosesAt, event.timezone)}
            </small>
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
          <button
            className="button primary"
            disabled={!open || my.isPending || action.isPending}
            onClick={() => void action.run({ eventId: event.id })}
          >
            {action.isPending
              ? "Registering…"
              : open
                ? "Register for event"
                : "Registration closed"}
          </button>
        )}
      </div>
      <ErrorMessage error={action.error ?? my.error} />
    </>
  );
}
export function SessionActions({
  session,
  event,
}: {
  session: Session;
  event: Event;
}) {
  const my = useRead("my"),
    meta = useRead("meta"),
    reserve = useAction("reserve", "Session reserved"),
    cancel = useAction("cancelReservation", "Reservation cancelled"),
    bookmark = useAction("bookmark", "Personal agenda updated");
  const parent = my.data?.registrations.find(
    (r) => r.eventId === event.id && r.status === "CONFIRMED",
  );
  const reservation = my.data?.reservations.find(
    (r) =>
      r.sessionId === session.id &&
      r.registrationId === parent?.id &&
      r.status === "CONFIRMED",
  );
  const saved = my.data?.bookmarks.some(
    (b) => b.registrationId === parent?.id && b.sessionId === session.id,
  );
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
            {session.mode === "OPEN"
              ? "attend or save sessions"
              : "reserve a place"}
            .
          </span>
        ) : (
          <>
            {session.mode === "OPEN" ? (
              <span className="open-access">
                Open access for registered attendees
              </span>
            ) : reservation ? (
              <>
                <span className="reserved-label">
                  {reservation.attendance
                    ? "Checked in"
                    : "Reservation confirmed"}
                </span>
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
                      Your event registration stays confirmed. An independent
                      bookmark stays in your agenda.
                    </Confirm>
                  )}
              </>
            ) : (
              <button
                className="button primary small-button"
                disabled={!eligible || reserve.isPending}
                onClick={() =>
                  void reserve.run({ eventId: event.id, sessionId: session.id })
                }
              >
                {reserve.isPending
                  ? "Reserving…"
                  : eligible
                    ? "Reserve session"
                    : "Reservations closed"}
              </button>
            )}
            {(publicSession || saved) && (
              <button
                aria-pressed={!!saved}
                className={
                  "button secondary small-button " + (saved ? "bookmarked" : "")
                }
                disabled={bookmark.isPending}
                onClick={() =>
                  void bookmark.run({
                    registrationId: parent.id,
                    sessionId: session.id,
                    remove: !!saved,
                  })
                }
              >
                <Bookmark size={15} fill={saved ? "currentColor" : "none"} />
                {saved ? "Saved to agenda" : "Save to agenda"}
              </button>
            )}
          </>
        )}
      </div>
      <ErrorMessage error={reserve.error ?? cancel.error ?? bookmark.error} />
    </>
  );
}
