package ecms.planning.application.commands.cancelevent;

import ecms.shared.Principal;
import java.util.UUID;

public record CancelEventCommand(Principal actor, UUID id) {}
