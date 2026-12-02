package ecms.modules.planning.application.ports.dao;

import ecms.modules.planning.application.readmodel.RoomView;
import ecms.modules.planning.application.readmodel.SpeakerView;
import ecms.modules.planning.application.readmodel.VenueView;
import ecms.shared.Page;
import ecms.shared.Principal;
import ecms.shared.ReadOptions;
import java.time.*;
import java.util.*;

public interface CatalogueDao {
  Page<VenueView> listVenues(Principal actor, ReadOptions options);

  VenueView getVenue(Principal actor, UUID vid);

  Page<RoomView> listRooms(Principal actor, ReadOptions options);

  RoomView getRoom(Principal actor, UUID roomId);

  Page<SpeakerView> listSpeakers(Principal actor, ReadOptions options);

  SpeakerView getSpeaker(Principal actor, UUID speakerId);
}
