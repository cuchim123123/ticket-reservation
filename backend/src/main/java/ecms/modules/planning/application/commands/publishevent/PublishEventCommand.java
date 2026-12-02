package ecms.modules.planning.application.commands.publishevent;

import ecms.shared.Principal;
import java.util.UUID;

public record PublishEventCommand(Principal actor, UUID id) {}
