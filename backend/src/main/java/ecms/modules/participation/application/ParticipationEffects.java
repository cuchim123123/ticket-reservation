package ecms.modules.participation.application;

import ecms.modules.participation.application.ports.repositories.ParticipationStore;
import ecms.modules.participation.application.publicapi.ParticipationAccess;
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
    store.cancelEvent(e, now);
  }

  public void cancelSession(UUID e, UUID s, boolean pub, Instant now) {
    store.cancelSession(s, now);
  }
}
