package ecms.modules.planning.application.queries.getspeaker;

import ecms.shared.Principal;
import java.util.UUID;

public record GetSpeakerQuery(Principal actor, UUID speakerId) {}
