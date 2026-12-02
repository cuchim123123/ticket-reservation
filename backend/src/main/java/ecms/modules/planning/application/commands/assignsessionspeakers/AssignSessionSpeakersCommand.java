package ecms.modules.planning.application.commands.assignsessionspeakers;

import ecms.shared.Principal;
import java.util.List;
import java.util.UUID;

public record AssignSessionSpeakersCommand(
    Principal actor, UUID eventId, UUID sessionId, List<UUID> speakerIds) {
  public AssignSessionSpeakersCommand {
    speakerIds = List.copyOf(speakerIds);
  }
}
