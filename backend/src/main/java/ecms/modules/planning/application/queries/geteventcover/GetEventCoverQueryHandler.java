package ecms.modules.planning.application.queries.geteventcover;

import ecms.modules.planning.application.model.*;
import ecms.modules.planning.application.ports.dao.*;
import ecms.modules.planning.application.ports.repositories.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public final class GetEventCoverQueryHandler {
  private final EventCoverDao covers;

  public GetEventCoverQueryHandler(EventCoverDao covers) {
    this.covers = covers;
  }

  public EventCover execute(GetEventCoverQuery input) {
    return covers.findVisible(input.eventId(), input.viewer());
  }
}
