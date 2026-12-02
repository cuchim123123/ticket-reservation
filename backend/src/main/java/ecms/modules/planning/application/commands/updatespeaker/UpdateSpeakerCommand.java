package ecms.modules.planning.application.commands.updatespeaker;

import ecms.modules.planning.application.model.SpeakerPatch;
import ecms.shared.Principal;
import java.util.UUID;

public record UpdateSpeakerCommand(Principal actor, UUID id, SpeakerPatch change) {}
