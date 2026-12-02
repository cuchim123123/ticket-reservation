package ecms.modules.planning.application.queries.publicagenda;

import ecms.shared.Principal;
import java.time.LocalDate;
import java.util.UUID;

public record PublicAgendaQuery(
    Principal viewer, UUID eid, LocalDate day, UUID roomId, String mode) {}
