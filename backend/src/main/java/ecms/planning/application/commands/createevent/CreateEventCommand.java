package ecms.planning.application.commands.createevent;

import ecms.planning.domain.valueobjects.EventDetails;
import ecms.shared.Principal;

public record CreateEventCommand(Principal actor, EventDetails details) {}
