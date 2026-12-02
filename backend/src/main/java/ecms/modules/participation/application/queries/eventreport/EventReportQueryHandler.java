package ecms.modules.participation.application.queries.eventreport;

import ecms.modules.participation.application.ports.dao.OperationsDao;
import ecms.modules.participation.application.readmodel.ReportView;

public final class EventReportQueryHandler {
  private final OperationsDao dao;

  public EventReportQueryHandler(OperationsDao dao) {
    this.dao = dao;
  }

  public ReportView execute(EventReportQuery input) {
    return dao.eventReport(input.actor(), input.eid());
  }
}
