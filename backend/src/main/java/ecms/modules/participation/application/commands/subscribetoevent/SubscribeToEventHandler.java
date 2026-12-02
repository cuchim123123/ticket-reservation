package ecms.modules.participation.application.commands.subscribetoevent;

import ecms.modules.participation.application.*;
import ecms.modules.participation.application.ports.repositories.SubscriptionRepository;
import ecms.shared.*;
import java.time.Clock;

public final class SubscribeToEventHandler {
  private final ActorAccess actors;
  private final PlanningFacts planning;
  private final SubscriptionRepository subscriptions;
  private final TransactionRunner tx;
  private final Clock clock;

  public SubscribeToEventHandler(
      ActorAccess actors,
      PlanningFacts planning,
      SubscriptionRepository subscriptions,
      TransactionRunner tx,
      Clock clock) {
    this.actors = actors;
    this.planning = planning;
    this.subscriptions = subscriptions;
    this.tx = tx;
    this.clock = clock;
  }

  public void execute(SubscribeToEventCommand input) {
    tx.required(
        () -> {
          actors.lock(input.actor(), java.util.List.of());
          actors.requireRole(input.actor(), Role.ATTENDEE);
          var event = planning.lockEvent(input.eventId());
          if (subscriptions.contains(input.actor().id(), input.eventId())) return null;
          BusinessFailure.require(
              java.util.Set.of(EventStatus.PUBLISHED, EventStatus.ONGOING, EventStatus.COMPLETED)
                  .contains(event.status()),
              "NOT_FOUND",
              "This event is unavailable.");
          subscriptions.subscribe(input.actor().id(), input.eventId(), clock.instant());
          return null;
        });
  }
}
