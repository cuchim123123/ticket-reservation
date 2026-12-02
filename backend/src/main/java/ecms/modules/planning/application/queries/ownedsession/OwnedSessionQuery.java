package ecms.modules.planning.application.queries.ownedsession;

import ecms.shared.Principal;
import java.util.UUID;

public record OwnedSessionQuery(Principal actor, UUID eid, UUID sid) {}
