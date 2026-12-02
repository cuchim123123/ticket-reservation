package ecms.modules.planning.application.queries.getvenue;

import ecms.shared.Principal;
import java.util.UUID;

public record GetVenueQuery(Principal actor, UUID vid) {}
