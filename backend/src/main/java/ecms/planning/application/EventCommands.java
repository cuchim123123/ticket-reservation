package ecms.planning.application;

import static ecms.shared.BusinessFailure.require;

import ecms.planning.domain.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public final class EventCommands {
  private final PlanningStore store;
  private final ActorAccess actors;
  private final ParticipationImpact impact;
  private final TransactionRunner tx;
  private final Clock clock;
  private final SchedulingPolicy policy;

  public EventCommands(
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

  public UUID save(Principal p, UUID id, EventDetails details) {
    return tx.required(
        () -> {
          require(
              actors.lock(p, List.of()).equals("ORGANIZER"),
              "FORBIDDEN",
              "Organizer access required.");
          Event event;
          if (id == null) event = Event.draft(p.id(), details);
          else {
            event = store.lockEvent(id);
            event.requireOwner(p.id());
            event.revise(details, impact.registrations(id), store.programme(id), clock.instant());
          }
          store.save(event);
          return event.id();
        });
  }

  public UUID edit(Principal p, UUID id, java.util.function.UnaryOperator<EventDetails> change) {
    return tx.required(
        () -> {
          require(
              actors.lock(p, List.of()).equals("ORGANIZER"),
              "FORBIDDEN",
              "Organizer access required.");
          var e = store.lockEvent(id);
          e.requireOwner(p.id());
          e.revise(
              change.apply(e.details()),
              impact.registrations(id),
              store.programme(id),
              clock.instant());
          store.save(e);
          return id;
        });
  }

  public UUID transition(Principal p, UUID id, String action) {
    return tx.required(
        () -> {
          require(
              actors.lock(p, List.of()).equals("ORGANIZER"),
              "FORBIDDEN",
              "Organizer access required.");
          var e = store.lockEvent(id);
          e.requireOwner(p.id());
          var sessions = store.programme(id);
          if (action.equals("publish") || action.equals("cancel"))
            store.lockAllocations(
                sessions.stream()
                    .filter(s -> s.allocation() != null)
                    .map(s -> s.allocation().roomId())
                    .toList(),
                sessions.stream().flatMap(s -> s.speakers().stream()).toList());
          var now = clock.instant();
          switch (action) {
            case "publish" -> {
              for (var s : sessions)
                if (s.status().equals("SCHEDULED"))
                  policy.validate(
                      s, s.allocation(), e, store.facts(s, s.allocation(), s.speakers()));
              e.publish(sessions, now);
              for (var s : sessions) {
                s.markPublic(now);
                store.save(s);
              }
            }
            case "start" -> e.start(now);
            case "complete" -> e.complete(now);
            case "cancel" -> {
              if (e.cancel(now)) {
                for (var s : sessions) {
                  s.cancelByEvent();
                  store.save(s);
                }
                impact.cancelEvent(id, now);
              }
            }
            default -> throw BusinessFailure.missing();
          }
          store.save(e);
          return id;
        });
  }

  public UUID staff(Principal p, UUID eid, List<UUID> staff) {
    return tx.required(
        () -> {
          var selected = Values.unique(staff);
          require(
              actors.lock(p, selected).equals("ORGANIZER"),
              "FORBIDDEN",
              "Organizer access required.");
          var event = store.lockEvent(eid);
          event.requireOwner(p.id());
          require(
              !event.terminal(),
              "INVALID_STATE",
              "Staff assignments are closed on terminal events.");
          store.replaceStaff(eid, selected);
          return eid;
        });
  }
}
