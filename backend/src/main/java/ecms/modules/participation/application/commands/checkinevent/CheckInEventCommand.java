package ecms.modules.participation.application.commands.checkinevent;

import static ecms.shared.BusinessFailure.*;

import ecms.shared.Principal;
import java.util.UUID;

public record CheckInEventCommand(Principal actor, UUID eventId, String code) {}
