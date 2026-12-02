package ecms.modules.planning.application.commands.createroom;

import ecms.modules.planning.domain.entities.Catalogue.*;
import ecms.shared.Principal;

public record CreateRoomCommand(Principal actor, Room proposal) {}
