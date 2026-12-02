package ecms.modules.planning.application.queries.listvenues;

import ecms.modules.planning.application.ports.dao.CatalogueDao;
import ecms.modules.planning.application.readmodel.VenueView;
import ecms.shared.Page;

public final class ListVenuesQueryHandler {
  private final CatalogueDao dao;

  public ListVenuesQueryHandler(CatalogueDao dao) {
    this.dao = dao;
  }

  public Page<VenueView> execute(ListVenuesQuery input) {
    return dao.listVenues(input.actor(), input.options());
  }
}
