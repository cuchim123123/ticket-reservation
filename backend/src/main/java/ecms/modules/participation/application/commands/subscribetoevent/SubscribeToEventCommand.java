package ecms.modules.participation.application.commands.subscribetoevent;

import ecms.shared.Principal;
import java.util.UUID;

public record SubscribeToEventCommand(Principal actor, UUID eventId) {}
