package ecms.modules.planning.application.commands.createvenue;

import ecms.modules.planning.domain.entities.Catalogue.*;
import ecms.shared.Principal;

public record CreateVenueCommand(Principal actor, Venue proposal) {}
