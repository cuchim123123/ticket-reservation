package ecms.participation.application;

import ecms.shared.*;
import java.util.*;

public interface ParticipationRead {
  Map<String, Object> personal(Principal p);

  Page<Map<String, Object>> registrations(Principal p, ReadOptions o);

  Map<String, Object> registration(Principal p, UUID rid);

  Page<Map<String, Object>> reservations(Principal p, ReadOptions o);

  Map<String, Object> participants(Principal p, UUID eid);

  Page<Map<String, Object>> participantRegistrations(Principal p, UUID eid, ReadOptions o);

  Page<Map<String, Object>> participantReservations(Principal p, UUID eid, UUID sid, ReadOptions o);

  Map<String, Object> report(Principal p, UUID eid);

  Page<Map<String, Object>> agenda(Principal p, ReadOptions o);

  Page<Map<String, Object>> notices(Principal p, ReadOptions o);
}
