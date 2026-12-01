package ecms.planning.application.commands.createvenue;

import ecms.planning.domain.entities.Catalogue.*;
import ecms.shared.Principal;

public record CreateVenueCommand(Principal actor, Venue proposal) {}
