package ecms.planning.application.queries.listvenues;

import ecms.planning.application.ports.dao.CatalogueDao;
import ecms.planning.application.readmodel.VenueView;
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
