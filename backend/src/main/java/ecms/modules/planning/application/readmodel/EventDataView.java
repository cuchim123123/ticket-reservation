package ecms.modules.planning.application.readmodel;

import ecms.shared.EventView;
import java.util.List;
import java.util.Map;

public record EventDataView(
    EventView event,
    List<SessionView> sessions,
    List<RoomView> rooms,
    List<VenueView> venues,
    List<PublicSpeakerView> speakers,
    Map<String, Integer> counts,
    Integer confirmed) {
  public EventDataView {
    sessions = List.copyOf(sessions);
    rooms = List.copyOf(rooms);
    venues = List.copyOf(venues);
    speakers = List.copyOf(speakers);
  }
}
