package ecms.modules.planning.application.queries.eventworkspace;

import ecms.shared.Principal;
import java.util.UUID;

public record EventWorkspaceQuery(Principal actor, UUID eid) {}
