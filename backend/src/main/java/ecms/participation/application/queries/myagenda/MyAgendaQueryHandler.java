package ecms.participation.application.queries.myagenda;

import ecms.participation.application.ports.dao.PersonalDao;
import ecms.participation.application.readmodel.AgendaEntryView;
import ecms.shared.Page;

public final class MyAgendaQueryHandler {
  private final PersonalDao dao;

  public MyAgendaQueryHandler(PersonalDao dao) {
    this.dao = dao;
  }

  public Page<AgendaEntryView> execute(MyAgendaQuery input) {
    return dao.myAgenda(input.actor(), input.options());
  }
}
