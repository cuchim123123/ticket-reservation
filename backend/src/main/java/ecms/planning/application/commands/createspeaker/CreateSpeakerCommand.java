package ecms.planning.application.commands.createspeaker;

import ecms.planning.domain.entities.Catalogue.*;
import ecms.shared.Principal;

public record CreateSpeakerCommand(Principal actor, Speaker proposal) {}
