package ecms.modules.participation.application.commands.registerforevent;

import static ecms.shared.BusinessFailure.*;

import ecms.shared.Principal;
import java.util.UUID;

public record RegisterForEventCommand(Principal actor, UUID eventId) {}
