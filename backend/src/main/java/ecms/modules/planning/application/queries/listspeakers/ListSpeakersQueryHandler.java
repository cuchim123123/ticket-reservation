package ecms.modules.planning.application.queries.listspeakers;

import ecms.modules.planning.application.ports.dao.CatalogueDao;
import ecms.modules.planning.application.readmodel.SpeakerView;
import ecms.shared.Page;

public final class ListSpeakersQueryHandler {
  private final CatalogueDao dao;

  public ListSpeakersQueryHandler(CatalogueDao dao) {
    this.dao = dao;
  }

  public Page<SpeakerView> execute(ListSpeakersQuery input) {
    return dao.listSpeakers(input.actor(), input.options());
  }
}
