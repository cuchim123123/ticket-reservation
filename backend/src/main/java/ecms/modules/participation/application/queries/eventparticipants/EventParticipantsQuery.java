package ecms.modules.participation.application.queries.eventparticipants;

import ecms.shared.Principal;
import java.util.UUID;

public record EventParticipantsQuery(Principal actor, UUID eid) {}
