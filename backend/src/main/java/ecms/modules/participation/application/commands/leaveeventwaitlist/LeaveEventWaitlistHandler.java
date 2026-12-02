package ecms.modules.participation.application.commands.leaveeventwaitlist;

import ecms.modules.participation.application.*;
import ecms.modules.participation.application.ports.dao.*;
import ecms.modules.participation.application.ports.repositories.*;
import ecms.modules.participation.application.readmodel.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public final class LeaveEventWaitlistHandler {
  private final ActorAccess actors;
  private final PlanningFacts planning;
  private final WaitlistRepository waitlists;
  private final TransactionRunner tx;

  public LeaveEventWaitlistHandler(
      ActorAccess actors,
      PlanningFacts planning,
      WaitlistRepository waitlists,
      TransactionRunner tx) {
    this.actors = actors;
    this.planning = planning;
    this.waitlists = waitlists;
    this.tx = tx;
  }

  public void execute(LeaveEventWaitlistCommand input) {

    tx.required(
        () -> {
          actors.requireRole(input.actor(), Role.ATTENDEE);
          if (!waitlists.contains(input.eventId(), null, input.actor().id())) return null;
          planning.lockEvent(input.eventId());
          waitlists.leave(input.eventId(), null, input.actor().id());
          return null;
        });
  }
}
