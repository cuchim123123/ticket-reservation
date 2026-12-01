package ecms.participation.application;

import static ecms.shared.BusinessFailure.*;

import ecms.participation.domain.Registration;
import ecms.shared.*;
import java.time.Clock;
import java.util.*;
import java.util.function.Supplier;

public final class RegistrationCommands {
  private final ParticipationStore store;
  private final PlanningFacts planning;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;
  private final Supplier<String> codes;

  public RegistrationCommands(
      ParticipationStore s,
      PlanningFacts p,
      ActorAccess a,
      TransactionRunner t,
      Clock c,
      Supplier<String> codes) {
    store = s;
    planning = p;
    actors = a;
    tx = t;
    clock = c;
    this.codes = codes;
  }

  private void authorize(Principal p) {
    require(actors.lock(p, List.of()).equals("ATTENDEE"), "FORBIDDEN", "Attendee access required.");
  }

  public record Created(UUID id, String code) {}

  public Created register(Principal p, UUID eid) {
    return tx.required(
        () -> {
          authorize(p);
          var event = planning.lockEvent(eid);
          var now = clock.instant();
          if (Set.of("DRAFT", "CANCELLED").contains(event.status())) throw missing();
          require(
              event.status().equals("PUBLISHED"),
              "NOT_ELIGIBLE",
              "This event is not accepting registrations.");
          Values.window(now, event.open(), event.close(), "REGISTRATION_CLOSED");
          require(
              store.parent(eid, p.id()) == null,
              "ALREADY_REGISTERED",
              "You are already registered.");
          require(
              store.registrations(eid) < event.capacity(),
              "EVENT_FULL",
              "This event has reached capacity.");
          var r = Registration.confirm(eid, p.id(), codes.get(), now);
          store.save(r);
          store.notice(
              p.id(),
              eid,
              null,
              "REGISTRATION_CONFIRMED",
              "You’re registered",
              "Your event place is confirmed. Your code is available in My registrations.",
              now);
          return new Created(r.id(), r.code());
        });
  }

  public UUID cancel(Principal p, UUID rid) {
    return tx.required(
        () -> {
          authorize(p);
          var eventId = store.registration(rid).eventId();
          var event = planning.lockEvent(eventId);
          var now = clock.instant();
          var r = store.registration(rid);
          if (!r.attendeeId().equals(p.id())) throw missing();
          if (!r.confirmed()) return rid;
          var cancelled =
              r.cancel(event.deadline(), event.status(), store.eventAttendance(rid) != null, now);
          store.save(cancelled);
          store.cancelChildren(rid, now);
          store.notice(
              p.id(),
              eventId,
              null,
              "REGISTRATION_CANCELLED",
              "Registration cancelled",
              "Your registration and active reservations are cancelled.",
              now);
          return rid;
        });
  }
}
