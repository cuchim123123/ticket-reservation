package ecms.participation.application;

import static ecms.shared.BusinessFailure.*;

import ecms.shared.*;
import java.time.Clock;
import java.util.*;

public final class PersonalCommands {
  private final ParticipationStore store;
  private final PlanningFacts planning;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;

  public PersonalCommands(
      ParticipationStore s, PlanningFacts p, ActorAccess a, TransactionRunner t, Clock c) {
    store = s;
    planning = p;
    actors = a;
    tx = t;
    clock = c;
  }

  public void bookmark(Principal p, UUID rid, UUID sid, boolean remove) {
    tx.required(
        () -> {
          require(
              actors.lock(p, List.of()).equals("ATTENDEE"),
              "FORBIDDEN",
              "Attendee access required.");
          var eid = store.registration(rid).eventId();
          planning.lockEvent(eid);
          var r = store.registration(rid);
          var s = planning.session(eid, sid);
          if (!r.attendeeId().equals(p.id())) throw missing();
          require(
              r.confirmed() && s.publicAt() != null && (remove || s.status().equals("SCHEDULED")),
              "NOT_ELIGIBLE",
              "A confirmed registration and available public session are required.");
          store.bookmark(rid, eid, sid, remove, clock.instant());
          return null;
        });
  }

  public UUID read(Principal p, UUID id) {
    return tx.required(
        () -> {
          require(
              actors.lock(p, List.of()).equals("ATTENDEE"),
              "FORBIDDEN",
              "Attendee access required.");
          return store.readNotice(id, p.id(), clock.instant());
        });
  }
}
