package ecms.modules.planning.application.queries.deskevent;

import ecms.shared.Principal;
import java.util.UUID;

public record DeskEventQuery(Principal actor, UUID eid) {}
