package ecms.planning.application.queries.listspeakers;

import ecms.planning.application.ports.dao.CatalogueDao;
import ecms.planning.application.readmodel.SpeakerView;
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
