package ecms.planning.application.queries.getroom;

import ecms.shared.Principal;
import java.util.UUID;

public record GetRoomQuery(Principal actor, UUID roomId) {}
