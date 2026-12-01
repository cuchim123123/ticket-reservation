package ecms.planning.application.queries.getroom;

import ecms.planning.application.ports.dao.CatalogueDao;
import ecms.planning.application.readmodel.RoomView;

public final class GetRoomQueryHandler {
  private final CatalogueDao dao;

  public GetRoomQueryHandler(CatalogueDao dao) {
    this.dao = dao;
  }

  public RoomView execute(GetRoomQuery input) {
    return dao.getRoom(input.actor(), input.roomId());
  }
}
