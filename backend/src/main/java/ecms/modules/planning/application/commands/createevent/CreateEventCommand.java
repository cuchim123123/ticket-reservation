package ecms.modules.planning.application.commands.createevent;

import ecms.modules.planning.domain.valueobjects.EventDetails;
import ecms.shared.Principal;

public record CreateEventCommand(Principal actor, EventDetails details) {}
