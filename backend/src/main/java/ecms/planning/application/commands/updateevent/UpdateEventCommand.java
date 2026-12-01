package ecms.planning.application.commands.updateevent;

import ecms.planning.application.model.EventDetailsPatch;
import ecms.shared.Principal;
import java.util.UUID;

public record UpdateEventCommand(Principal actor, UUID id, EventDetailsPatch change) {}
