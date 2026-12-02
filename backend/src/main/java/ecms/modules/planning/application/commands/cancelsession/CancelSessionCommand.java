package ecms.modules.planning.application.commands.cancelsession;

import ecms.shared.Principal;
import java.util.UUID;

public record CancelSessionCommand(Principal actor, UUID eventId, UUID sessionId) {}
