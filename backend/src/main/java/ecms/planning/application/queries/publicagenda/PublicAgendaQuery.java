package ecms.planning.application.queries.publicagenda;

import java.time.LocalDate;
import java.util.UUID;

public record PublicAgendaQuery(UUID eid, LocalDate day, UUID roomId, String mode) {}
