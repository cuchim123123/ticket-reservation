package ecms.planning.application.queries.getvenue;

import ecms.planning.application.ports.dao.CatalogueDao;
import ecms.planning.application.readmodel.VenueView;

public final class GetVenueQueryHandler {
  private final CatalogueDao dao;

  public GetVenueQueryHandler(CatalogueDao dao) {
    this.dao = dao;
  }

  public VenueView execute(GetVenueQuery input) {
    return dao.getVenue(input.actor(), input.vid());
  }
}
