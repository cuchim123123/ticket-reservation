package ecms.modules.planning.application.queries.publicevent;

import ecms.shared.Principal;
import java.util.UUID;

public record PublicEventQuery(Principal viewer, UUID eid) {}
