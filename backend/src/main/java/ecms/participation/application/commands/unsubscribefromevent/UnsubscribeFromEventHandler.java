package ecms.participation.application.commands.unsubscribefromevent;

import ecms.participation.application.*;
import ecms.participation.application.ports.repositories.SubscriptionRepository;
import ecms.shared.*;

public final class UnsubscribeFromEventHandler {
  private final ActorAccess actors;
  private final PlanningFacts planning;
  private final SubscriptionRepository subscriptions;
  private final TransactionRunner tx;

  public UnsubscribeFromEventHandler(
      ActorAccess actors,
      PlanningFacts planning,
      SubscriptionRepository subscriptions,
      TransactionRunner tx) {
    this.actors = actors;
    this.planning = planning;
    this.subscriptions = subscriptions;
    this.tx = tx;
  }

  public void execute(UnsubscribeFromEventCommand input) {
    tx.required(
        () -> {
          actors.lock(input.actor(), java.util.List.of());
          actors.requireRole(input.actor(), Role.ATTENDEE);
          if (!subscriptions.contains(input.actor().id(), input.eventId())) return null;
          planning.lockEvent(input.eventId());
          subscriptions.unsubscribe(input.actor().id(), input.eventId());
          return null;
        });
  }
}
