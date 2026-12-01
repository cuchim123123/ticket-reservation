package ecms.planning.application.commands.completeevent;

import ecms.shared.Principal;
import java.util.UUID;

public record CompleteEventCommand(Principal actor, UUID id) {}
