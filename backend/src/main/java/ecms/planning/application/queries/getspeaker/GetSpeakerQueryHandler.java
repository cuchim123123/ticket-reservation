package ecms.planning.application.queries.getspeaker;

import ecms.planning.application.ports.dao.CatalogueDao;
import ecms.planning.application.readmodel.SpeakerView;

public final class GetSpeakerQueryHandler {
  private final CatalogueDao dao;

  public GetSpeakerQueryHandler(CatalogueDao dao) {
    this.dao = dao;
  }

  public SpeakerView execute(GetSpeakerQuery input) {
    return dao.getSpeaker(input.actor(), input.speakerId());
  }
}
