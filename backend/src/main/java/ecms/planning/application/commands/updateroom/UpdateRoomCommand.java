package ecms.planning.application.commands.updateroom;

import ecms.planning.application.model.RoomPatch;
import ecms.shared.Principal;
import java.util.UUID;

public record UpdateRoomCommand(Principal actor, UUID id, RoomPatch change) {}
