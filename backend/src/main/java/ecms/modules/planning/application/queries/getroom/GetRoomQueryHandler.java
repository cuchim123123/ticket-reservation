package ecms.modules.planning.application.queries.getroom;

import ecms.modules.planning.application.ports.dao.CatalogueDao;
import ecms.modules.planning.application.readmodel.RoomView;

public final class GetRoomQueryHandler {
  private final CatalogueDao dao;

  public GetRoomQueryHandler(CatalogueDao dao) {
    this.dao = dao;
  }

  public RoomView execute(GetRoomQuery input) {
    return dao.getRoom(input.actor(), input.roomId());
  }
}
