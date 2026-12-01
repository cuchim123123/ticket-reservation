package ecms.planning.application.commands.createroom;

import ecms.planning.domain.entities.Catalogue.*;
import ecms.shared.Principal;

public record CreateRoomCommand(Principal actor, Room proposal) {}
