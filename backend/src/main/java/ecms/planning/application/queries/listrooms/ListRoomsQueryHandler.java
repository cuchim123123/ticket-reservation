package ecms.planning.application.queries.listrooms;

import ecms.planning.application.ports.dao.CatalogueDao;
import ecms.planning.application.readmodel.RoomView;
import ecms.shared.Page;

public final class ListRoomsQueryHandler {
  private final CatalogueDao dao;

  public ListRoomsQueryHandler(CatalogueDao dao) {
    this.dao = dao;
  }

  public Page<RoomView> execute(ListRoomsQuery input) {
    return dao.listRooms(input.actor(), input.options());
  }
}
