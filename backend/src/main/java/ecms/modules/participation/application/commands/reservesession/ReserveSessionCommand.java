package ecms.modules.participation.application.commands.reservesession;

import static ecms.shared.BusinessFailure.*;

import ecms.shared.Principal;
import java.util.UUID;

public record ReserveSessionCommand(Principal actor, UUID eventId, UUID sessionId) {}
