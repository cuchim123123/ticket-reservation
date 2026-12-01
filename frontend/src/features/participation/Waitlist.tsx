import { Link } from "react-router-dom";
import { Clock3 } from "lucide-react";
import { useAction, useRead } from "../../app/state";
import type { WaitlistEntry, Session } from "../../api/contracts/types";
import { ErrorMessage, QueryState } from "../../shared/ui";

export function WaitlistControl({
  eventId,
  sessionId,
  joined,
  full,
  eligible,
}: {
  eventId: string;
  sessionId?: string;
  joined: boolean;
  full: boolean;
  eligible: boolean;
}) {
  const join = useAction("joinWaitlist", "Joined waitlist");
  const leave = useAction("leaveWaitlist", "Left waitlist");
  if (!joined && (!full || !eligible)) return null;
  return (
    <div className="waitlist-control">
      <div className="waitlist-line">
        {joined && (
          <span className="waitlist-chip">
            <Clock3 size={15} /> Waitlisted
          </span>
        )}
        <button
          type="button"
          className="button secondary small-button"
          disabled={join.isPending || leave.isPending}
          onClick={() =>
            void (joined ? leave : join).run({ eventId, sessionId })
          }
        >
          {joined ? "Leave waitlist" : "Join waitlist"}
        </button>
      </div>
      {joined && <small>A place isn’t held. Check availability to book.</small>}
      <ErrorMessage error={join.error ?? leave.error} />
    </div>
  );
}
export function PersonalWaitlist({ entries }: { entries: WaitlistEntry[] }) {
  if (!entries.length) return null;
  return (
    <section className="surface personal-waitlist">
      <h2>Waitlists</h2>
      {entries.map((entry) => (
        <div
          className="personal-waitlist-row"
          key={entry.eventId + "/" + entry.sessionId}
        >
          <div>
            <Link className="row-title" to={"/events/" + entry.eventId}>
              {entry.sessionTitle ?? entry.eventTitle}
            </Link>
            {entry.sessionTitle && <p>{entry.eventTitle}</p>}
          </div>
          <WaitlistControl
            eventId={entry.eventId}
            sessionId={entry.sessionId ?? undefined}
            joined={true}
            full={false}
            eligible={false}
          />
        </div>
      ))}
    </section>
  );
}
export function WaitlistCounts({
  eventId,
  sessions,
}: {
  eventId: string;
  sessions: Session[];
}) {
  const q = useRead("waitlistCounts", { id: eventId });
  const counts = new Map(q.data?.entries.map((e) => [e.sessionId, e.count]));
  return (
    <section className="surface organizer-waitlist">
      <h2>Waitlist</h2>
      <QueryState pending={q.isPending} error={q.error} retry={q.refetch}>
        <dl className="detail-list">
          <div>
            <dt>Event places</dt>
            <dd>{counts.get(null) ?? 0} waiting</dd>
          </div>
          {sessions
            .filter(
              (s) =>
                s.mode === "RESERVATION_REQUIRED" &&
                (counts.get(s.id) ?? 0) > 0,
            )
            .map((s) => (
              <div key={s.id}>
                <dt>{s.title}</dt>
                <dd>{counts.get(s.id)} waiting</dd>
              </div>
            ))}
        </dl>
      </QueryState>
    </section>
  );
}
