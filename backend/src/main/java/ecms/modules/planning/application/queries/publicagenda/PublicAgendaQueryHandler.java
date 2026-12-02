package ecms.modules.planning.application.queries.publicagenda;

import ecms.modules.planning.application.ports.dao.ProgrammeDao;
import ecms.modules.planning.application.readmodel.EventDataView;
import java.time.ZoneId;

public final class PublicAgendaQueryHandler {
  private final ProgrammeDao dao;

  public PublicAgendaQueryHandler(ProgrammeDao dao) {
    this.dao = dao;
  }

  public EventDataView execute(PublicAgendaQuery input) {
    var data = dao.publicAgenda(input.viewer(), input.eid());
    var zone = ZoneId.of(data.event().timezone());
    var sessions =
        data.sessions().stream()
            .filter(
                s ->
                    (input.roomId() == null || input.roomId().equals(s.roomId()))
                        && (input.mode() == null || input.mode().equals(s.mode()))
                        && (input.day() == null
                            || (s.startsAt()
                                    .isBefore(
                                        input.day().plusDays(1).atStartOfDay(zone).toInstant())
                                && s.endsAt().isAfter(input.day().atStartOfDay(zone).toInstant()))))
            .toList();
    return new EventDataView(
        data.event(),
        sessions,
        data.rooms(),
        data.venues(),
        data.speakers(),
        data.counts(),
        data.confirmed());
  }
}
