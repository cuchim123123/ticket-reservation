package ecms.modules.participation.application.readmodel;

import java.util.List;
import java.util.UUID;

public record ReportView(
    UUID eventId,
    Integer confirmed,
    Integer cancelled,
    Integer checkedIn,
    Double rate,
    List<SessionReportView> sessions) {
  public ReportView {
    sessions = List.copyOf(sessions);
  }
}
