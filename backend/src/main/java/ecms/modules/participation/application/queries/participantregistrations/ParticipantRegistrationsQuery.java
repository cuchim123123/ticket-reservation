package ecms.modules.participation.application.queries.participantregistrations;

import ecms.shared.Principal;
import ecms.shared.ReadOptions;
import java.util.UUID;

public record ParticipantRegistrationsQuery(Principal actor, UUID eid, ReadOptions options) {}
