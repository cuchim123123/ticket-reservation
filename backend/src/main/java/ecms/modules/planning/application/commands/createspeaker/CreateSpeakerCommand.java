package ecms.modules.planning.application.commands.createspeaker;

import ecms.modules.planning.domain.entities.Catalogue.*;
import ecms.shared.Principal;

public record CreateSpeakerCommand(Principal actor, Speaker proposal) {}
