package ecms.modules.planning.application.queries.ownedsessions;

import ecms.shared.Principal;
import ecms.shared.ReadOptions;
import java.util.UUID;

public record OwnedSessionsQuery(Principal actor, UUID eid, ReadOptions options) {}
