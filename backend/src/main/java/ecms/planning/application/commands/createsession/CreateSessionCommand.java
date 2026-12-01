package ecms.planning.application.commands.createsession;

import ecms.planning.domain.valueobjects.SessionDetails;
import ecms.shared.Principal;
import java.util.UUID;

public record CreateSessionCommand(Principal actor, UUID eventId, SessionDetails details) {}
