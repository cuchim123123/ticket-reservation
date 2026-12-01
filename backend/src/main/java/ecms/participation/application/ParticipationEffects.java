package ecms.participation.application;

import ecms.participation.application.ports.repositories.ParticipationStore;
import ecms.participation.application.publicapi.ParticipationAccess;
import java.time.Instant;
import java.util.UUID;

public final class ParticipationEffects implements ParticipationAccess {
  private final ParticipationStore store;

  public ParticipationEffects(ParticipationStore store) {
    this.store = store;
  }

  public int registrations(UUID e) {
    return store.registrations(e);
  }

  public int reservations(UUID s) {
    return store.reservations(s);
  }

  public boolean history(UUID s) {
    return store.history(s);
  }

  public boolean activeReferences(UUID u) {
    return store.activeReferences(u);
  }

  public void cancelEvent(UUID e, Instant now) {
    store.noticeEvent(
        e,
        null,
        "EVENT_CANCELLED",
        "Event cancelled",
        "Your event registration and active reservations are cancelled.",
        now);
    store.cancelEvent(e, now);
  }

  public void cancelSession(UUID e, UUID s, boolean pub, Instant now) {
    if (pub)
      store.noticeEvent(
          e,
          s,
          "SESSION_CANCELLED",
          "Session cancelled",
          "A session has been cancelled. Review your agenda.",
          now);
    store.cancelSession(s, now);
  }

  public void scheduleChanged(UUID e, UUID s, Instant now) {
    store.noticeEvent(
        e,
        s,
        "SCHEDULE_CHANGED",
        "Schedule updated",
        "The programme has changed. Review the updated agenda.",
        now);
  }
}
