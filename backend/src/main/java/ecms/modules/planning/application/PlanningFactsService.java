package ecms.modules.planning.application;

import ecms.modules.planning.application.ports.repositories.PlanningStore;
import ecms.modules.planning.application.publicapi.PlanningAccess;
import java.util.UUID;

public final class PlanningFactsService implements PlanningAccess {
  private final PlanningStore store;

  public PlanningFactsService(PlanningStore store) {
    this.store = store;
  }

  public EventFacts lockEvent(UUID id) {
    var e = store.lockEvent(id);
    var d = e.details();
    return new EventFacts(
        id,
        e.status(),
        d.startsAt(),
        d.endsAt(),
        d.capacity(),
        d.registrationOpensAt(),
        d.registrationClosesAt(),
        d.cancellationDeadline());
  }

  public SessionFacts session(UUID eid, UUID sid) {
    var s = store.session(eid, sid);
    var a = s.allocation();
    return new SessionFacts(
        sid,
        eid,
        s.status(),
        s.details().mode(),
        a == null ? null : a.startsAt(),
        a == null ? null : a.endsAt(),
        s.details().capacity(),
        a == null ? null : a.reservationOpensAt(),
        a == null ? null : a.reservationClosesAt(),
        s.publicAt());
  }

  public boolean assigned(UUID e, UUID u) {
    return store.assigned(e, u);
  }

  public boolean activeReferences(UUID u) {
    return store.activeReferences(u);
  }
}
