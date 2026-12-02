package ecms.modules.participation.application.ports.repositories;

import java.time.Instant;
import java.util.*;

public interface AttendanceRepository {
  record Attendance(Instant checkedInAt, UUID staffId) {}

  Attendance eventAttendance(UUID rid);

  Attendance sessionAttendance(UUID rid);

  void eventCheckIn(UUID rid, UUID staff, Instant now);

  void sessionCheckIn(UUID rid, UUID staff, Instant now);
}
