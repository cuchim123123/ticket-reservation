package ecms.modules.planning.application.commands.startevent;

import ecms.shared.Principal;
import java.util.UUID;

public record StartEventCommand(Principal actor, UUID id) {}
