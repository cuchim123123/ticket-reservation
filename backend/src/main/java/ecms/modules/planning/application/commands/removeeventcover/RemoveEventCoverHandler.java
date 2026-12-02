package ecms.modules.planning.application.commands.removeeventcover;

import ecms.modules.planning.application.ActorAccess;
import ecms.modules.planning.application.model.*;
import ecms.modules.planning.application.ports.dao.*;
import ecms.modules.planning.application.ports.repositories.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public final class RemoveEventCoverHandler {
  private final ActorAccess actors;
  private final PlanningStore events;
  private final EventCoverRepository covers;
  private final TransactionRunner tx;
  private final Clock clock;

  public RemoveEventCoverHandler(
      ActorAccess actors,
      PlanningStore events,
      EventCoverRepository covers,
      TransactionRunner tx,
      Clock clock) {
    this.actors = actors;
    this.events = events;
    this.covers = covers;
    this.tx = tx;
    this.clock = clock;
  }

  public void execute(RemoveEventCoverCommand input) {
    tx.required(
        () -> {
          actors.lockOwned(input.actor(), input.eventId(), events).requireEditable(clock.instant());
          covers.remove(input.eventId());
          return null;
        });
  }
}
