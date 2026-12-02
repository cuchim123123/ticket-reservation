package ecms.modules.planning.application.readmodel;

import ecms.shared.EventView;
import java.util.List;
import java.util.Map;

public record WorkspaceView(
    EventView event,
    List<SessionView> sessions,
    List<RoomView> rooms,
    List<VenueView> venues,
    List<SpeakerView> speakers,
    Map<String, Integer> counts,
    List<UserView> staff,
    List<UserView> eligibleStaff,
    Integer confirmed,
    List<ActionView> allowedActions,
    List<String> editableFields) {
  public WorkspaceView {
    sessions = List.copyOf(sessions);
    rooms = List.copyOf(rooms);
    venues = List.copyOf(venues);
    speakers = List.copyOf(speakers);
    staff = List.copyOf(staff);
    eligibleStaff = List.copyOf(eligibleStaff);
    allowedActions = List.copyOf(allowedActions);
    editableFields = List.copyOf(editableFields);
  }
}
