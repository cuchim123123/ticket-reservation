package ecms.modules.planning.application.commands.assigneventstaff;

import ecms.shared.Principal;
import java.util.List;
import java.util.UUID;

public record AssignEventStaffCommand(Principal actor, UUID eventId, List<UUID> staff) {
  public AssignEventStaffCommand {
    staff = List.copyOf(staff);
  }
}
