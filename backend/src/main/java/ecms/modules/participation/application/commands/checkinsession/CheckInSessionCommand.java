package ecms.modules.participation.application.commands.checkinsession;

import static ecms.shared.BusinessFailure.*;

import ecms.shared.Principal;
import java.util.UUID;

public record CheckInSessionCommand(Principal actor, UUID eventId, UUID sessionId, String code) {}
