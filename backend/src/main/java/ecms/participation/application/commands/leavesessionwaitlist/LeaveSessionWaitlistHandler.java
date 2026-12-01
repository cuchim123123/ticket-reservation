package ecms.participation.application.commands.leavesessionwaitlist;

import ecms.participation.application.*;
import ecms.participation.application.ports.dao.*;
import ecms.participation.application.ports.repositories.*;
import ecms.participation.application.readmodel.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public final class LeaveSessionWaitlistHandler {
  private final ActorAccess actors;
  private final PlanningFacts planning;
  private final WaitlistRepository waitlists;
  private final TransactionRunner tx;

  public LeaveSessionWaitlistHandler(
      ActorAccess actors,
      PlanningFacts planning,
      WaitlistRepository waitlists,
      TransactionRunner tx) {
    this.actors = actors;
    this.planning = planning;
    this.waitlists = waitlists;
    this.tx = tx;
  }

  public void execute(LeaveSessionWaitlistCommand input) {

    tx.required(
        () -> {
          actors.requireRole(input.actor(), Role.ATTENDEE);
          if (!waitlists.contains(input.eventId(), input.sessionId(), input.actor().id()))
            return null;
          planning.lockEvent(input.eventId());
          waitlists.leave(input.eventId(), input.sessionId(), input.actor().id());
          return null;
        });
  }
}
