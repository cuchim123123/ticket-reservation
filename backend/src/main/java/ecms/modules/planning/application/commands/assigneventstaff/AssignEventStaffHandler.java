package ecms.modules.planning.application.commands.assigneventstaff;

import static ecms.shared.BusinessFailure.require;

import ecms.modules.planning.application.ActorAccess;
import ecms.modules.planning.application.ports.repositories.PlanningStore;
import ecms.shared.Role;
import ecms.shared.TransactionRunner;
import ecms.shared.Values;
import java.util.UUID;

public final class AssignEventStaffHandler {
  private final PlanningStore store;
  private final ActorAccess actors;
  private final TransactionRunner tx;

  public AssignEventStaffHandler(PlanningStore store, ActorAccess actors, TransactionRunner tx) {
    this.store = store;
    this.actors = actors;
    this.tx = tx;
  }

  public UUID execute(AssignEventStaffCommand input) {
    return tx.required(
        () -> {
          var selected = Values.unique(input.staff());
          require(
              actors.lock(input.actor(), selected) == Role.ORGANIZER,
              "FORBIDDEN",
              "Organizer access required.");
          var event = store.lockEvent(input.eventId());
          event.requireOwner(input.actor().id());
          require(
              !event.terminal(),
              "INVALID_STATE",
              "Staff assignments are closed on terminal events.");
          store.replaceStaff(input.eventId(), selected);
          return input.eventId();
        });
  }
}
