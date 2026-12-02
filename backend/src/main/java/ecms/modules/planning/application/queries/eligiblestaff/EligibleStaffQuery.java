package ecms.modules.planning.application.queries.eligiblestaff;

import ecms.shared.Principal;
import ecms.shared.ReadOptions;
import java.util.UUID;

public record EligibleStaffQuery(Principal actor, UUID eid, ReadOptions options) {}
