package ecms.modules.participation.application.queries.participantreservations;

import ecms.shared.Principal;
import ecms.shared.ReadOptions;
import java.util.UUID;

public record ParticipantReservationsQuery(
    Principal actor, UUID eid, UUID sid, ReadOptions options) {}
