package ecms.modules.planning.application.queries.assignedstaff;

import ecms.shared.Principal;
import ecms.shared.ReadOptions;
import java.util.UUID;

public record AssignedStaffQuery(Principal actor, UUID eid, ReadOptions options) {}
