package ecms.modules.planning.application.queries.getspeaker;

import ecms.modules.planning.application.ports.dao.CatalogueDao;
import ecms.modules.planning.application.readmodel.SpeakerView;

public final class GetSpeakerQueryHandler {
  private final CatalogueDao dao;

  public GetSpeakerQueryHandler(CatalogueDao dao) {
    this.dao = dao;
  }

  public SpeakerView execute(GetSpeakerQuery input) {
    return dao.getSpeaker(input.actor(), input.speakerId());
  }
}
