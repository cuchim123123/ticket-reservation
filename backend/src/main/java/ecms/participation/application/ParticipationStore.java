package ecms.participation.application;

import ecms.participation.domain.*;
import java.time.Instant;
import java.util.*;

public interface ParticipationStore {
  record Attendance(Instant checkedInAt, UUID staffId) {}

  Registration registration(UUID rid);

  Registration parent(UUID eid, UUID attendee);

  Registration byCode(UUID eid, String code);

  Reservation reservation(UUID rid);

  Reservation booking(UUID registration, UUID session);

  int registrations(UUID eid);

  int reservations(UUID sid);

  boolean history(UUID sid);

  boolean overlaps(UUID registration, Instant start, Instant end);

  void save(Registration registration);

  void save(Reservation reservation);

  Attendance eventAttendance(UUID rid);

  Attendance sessionAttendance(UUID rid);

  String attendeeName(UUID registrationId);

  void eventCheckIn(UUID rid, UUID staff, Instant now);

  void sessionCheckIn(UUID rid, UUID staff, Instant now);

  void cancelChildren(UUID registration, Instant now);

  void cancelEvent(UUID eid, Instant now);

  void cancelSession(UUID sid, Instant now);

  void notice(
      UUID user, UUID eid, UUID sid, String type, String title, String message, Instant now);

  void noticeEvent(UUID eid, UUID sid, String type, String title, String message, Instant now);

  boolean activeReferences(UUID user);

  void bookmark(UUID rid, UUID eid, UUID sid, boolean remove, Instant now);

  UUID readNotice(UUID id, UUID owner, Instant now);
}
