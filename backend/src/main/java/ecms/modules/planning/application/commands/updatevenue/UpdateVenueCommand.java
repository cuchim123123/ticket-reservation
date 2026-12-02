package ecms.modules.planning.application.commands.updatevenue;

import ecms.modules.planning.application.model.VenuePatch;
import ecms.shared.Principal;
import java.util.UUID;

public record UpdateVenueCommand(Principal actor, UUID id, VenuePatch change) {}
