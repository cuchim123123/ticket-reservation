package ecms.planning.application.commands.schedulesession;

import ecms.planning.domain.valueobjects.Allocation;
import ecms.shared.Principal;
import java.util.UUID;

public record ScheduleSessionCommand(
    Principal actor, UUID eventId, UUID sessionId, Allocation proposal) {}
