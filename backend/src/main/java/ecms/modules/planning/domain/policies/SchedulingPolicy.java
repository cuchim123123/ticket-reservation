package ecms.modules.planning.domain.policies;

import static ecms.shared.BusinessFailure.require;

import ecms.modules.planning.domain.entities.Event;
import ecms.modules.planning.domain.entities.Session;
import ecms.modules.planning.domain.valueobjects.Allocation;

public final class SchedulingPolicy {
  public record Facts(
      boolean active,
      int roomCapacity,
      boolean roomConflict,
      boolean speakersActive,
      boolean speakerConflict) {}

  public void validate(Session session, Allocation proposal, Event event, Facts facts) {
    proposal.validate(session.details().mode());
    require(
        event.details().range().contains(proposal.range()),
        "INVALID_INPUT",
        "Session times must fit its event.");
    require(facts.active(), "NOT_ELIGIBLE", "Choose an active room in an active venue.");
    require(
        session.details().capacity() <= facts.roomCapacity(),
        "INVALID_INPUT",
        "Session capacity exceeds the room.");
    require(
        !facts.roomConflict(),
        "ROOM_CONFLICT",
        "The selected room is occupied during that interval.");
    require(facts.speakersActive(), "NOT_ELIGIBLE", "An assigned speaker is inactive.");
    require(
        !facts.speakerConflict(),
        "SPEAKER_CONFLICT",
        "An assigned speaker has an overlapping session.");
  }
}
