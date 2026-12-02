package ecms.modules.participation.application.readmodel;

import java.util.List;

public record MyDataView(
    List<RegistrationDetailView> registrations,
    List<ReservationDetailView> reservations,
    List<BookmarkView> bookmarks,
    List<EventView> events,
    List<SessionView> sessions,
    List<RoomView> rooms,
    List<VenueView> venues,
    List<PublicSpeakerView> speakers,
    List<WaitlistEntryView> waitlist) {
  public MyDataView {
    registrations = List.copyOf(registrations);
    reservations = List.copyOf(reservations);
    bookmarks = List.copyOf(bookmarks);
    events = List.copyOf(events);
    sessions = List.copyOf(sessions);
    rooms = List.copyOf(rooms);
    venues = List.copyOf(venues);
    speakers = List.copyOf(speakers);
    waitlist = List.copyOf(waitlist);
  }
}
