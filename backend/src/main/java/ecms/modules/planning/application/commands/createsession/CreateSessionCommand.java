package ecms.modules.planning.application.commands.createsession;

import ecms.modules.planning.domain.valueobjects.SessionDetails;
import ecms.shared.Principal;
import java.util.UUID;

public record CreateSessionCommand(Principal actor, UUID eventId, SessionDetails details) {}
