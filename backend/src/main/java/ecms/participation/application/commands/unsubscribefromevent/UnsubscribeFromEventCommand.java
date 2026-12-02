package ecms.participation.application.commands.unsubscribefromevent;

import ecms.shared.Principal;
import java.util.UUID;

public record UnsubscribeFromEventCommand(Principal actor, UUID eventId) {}
