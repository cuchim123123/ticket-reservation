package ecms.modules.planning.application.commands.updatesession;

import ecms.modules.planning.application.model.SessionDetailsPatch;
import ecms.shared.Principal;
import java.util.UUID;

public record UpdateSessionCommand(
    Principal actor, UUID eventId, UUID sessionId, SessionDetailsPatch change) {}
