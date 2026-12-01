package ecms.planning.application.commands.updatespeaker;

import ecms.planning.application.model.SpeakerPatch;
import ecms.shared.Principal;
import java.util.UUID;

public record UpdateSpeakerCommand(Principal actor, UUID id, SpeakerPatch change) {}
