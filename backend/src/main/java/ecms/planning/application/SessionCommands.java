package ecms.planning.application;

import static ecms.shared.BusinessFailure.require;

import ecms.planning.domain.*;
import ecms.shared.*;
import java.time.Clock;
import java.util.*;

public final class SessionCommands {
  private final PlanningStore store;
  private final ActorAccess actors;
  private final ParticipationImpact impact;
  private final TransactionRunner tx;
  private final Clock clock;
  private final SchedulingPolicy policy;

  public SessionCommands(
      PlanningStore s,
      ActorAccess a,
      ParticipationImpact i,
      TransactionRunner t,
      Clock c,
      SchedulingPolicy p) {
    store = s;
    actors = a;
    impact = i;
    tx = t;
    clock = c;
    policy = p;
  }

  private Event owned(Principal p, UUID e) {
    require(
        actors.lock(p, List.of()).equals("ORGANIZER"), "FORBIDDEN", "Organizer access required.");
    var event = store.lockEvent(e);
    event.requireOwner(p.id());
    return event;
  }

  public UUID save(Principal p, UUID eid, UUID sid, SessionDetails details) {
    return tx.required(
        () -> {
          var event = owned(p, eid);
          Session session;
          if (sid == null) {
            event.requireEditable(clock.instant());
            session = Session.draft(eid, details);
          } else {
            session = store.session(eid, sid);
            if (session.allocation() != null)
              store.lockAllocations(List.of(session.allocation().roomId()), List.of());
            session.revise(
                details,
                event,
                impact.reservations(sid),
                session.allocation() == null
                    ? Integer.MAX_VALUE
                    : store.roomCapacity(session.allocation().roomId()),
                clock.instant());
          }
          store.save(session);
          return session.id();
        });
  }

  public UUID schedule(Principal p, UUID eid, UUID sid, Allocation proposal) {
    return tx.required(
        () -> {
          var event = owned(p, eid);
          var session = store.session(eid, sid);
          var rooms = new ArrayList<UUID>();
          rooms.add(proposal.roomId());
          if (session.allocation() != null) rooms.add(session.allocation().roomId());
          store.lockAllocations(rooms, session.speakers());
          var now = clock.instant();
          policy.validate(
              session, proposal, event, store.facts(session, proposal, session.speakers()));
          boolean changed =
              session.schedule(proposal, event, impact.reservations(sid), impact.history(sid), now);
          store.save(session);
          if (changed && session.publicAt() != null) impact.scheduleChanged(eid, sid, now);
          return sid;
        });
  }

  public UUID edit(
      Principal p, UUID eid, UUID sid, java.util.function.UnaryOperator<SessionDetails> change) {
    return tx.required(
        () -> {
          var e = owned(p, eid);
          var s = store.session(eid, sid);
          if (s.allocation() != null)
            store.lockAllocations(List.of(s.allocation().roomId()), List.of());
          s.revise(
              change.apply(s.details()),
              e,
              impact.reservations(sid),
              s.allocation() == null
                  ? Integer.MAX_VALUE
                  : store.roomCapacity(s.allocation().roomId()),
              clock.instant());
          store.save(s);
          return sid;
        });
  }

  public UUID speakers(Principal p, UUID eid, UUID sid, List<UUID> ids) {
    return tx.required(
        () -> {
          Values.unique(ids);
          var event = owned(p, eid);
          var session = store.session(eid, sid);
          var all = new ArrayList<>(session.speakers());
          all.addAll(ids);
          store.lockAllocations(
              session.allocation() == null ? List.of() : List.of(session.allocation().roomId()),
              all);
          var now = clock.instant();
          if (session.allocation() != null)
            policy.validate(
                session,
                session.allocation(),
                event,
                store.facts(session, session.allocation(), ids));
          else
            require(
                store.facts(session, null, ids).speakersActive(),
                "NOT_ELIGIBLE",
                "Choose active speakers.");
          boolean changed = session.replaceSpeakers(ids, event, now);
          store.save(session);
          if (changed && session.publicAt() != null) impact.scheduleChanged(eid, sid, now);
          return sid;
        });
  }

  public UUID cancel(Principal p, UUID eid, UUID sid) {
    return tx.required(
        () -> {
          var event = owned(p, eid);
          var session = store.session(eid, sid);
          store.lockAllocations(
              session.allocation() == null ? List.of() : List.of(session.allocation().roomId()),
              session.speakers());
          var now = clock.instant();
          if (session.cancel(event, now)) {
            store.save(session);
            impact.cancelSession(eid, sid, session.publicAt() != null, now);
          }
          return sid;
        });
  }
}
