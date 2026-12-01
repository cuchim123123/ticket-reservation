package ecms.planning.application.ports.repositories;

import ecms.planning.domain.entities.Event;
import ecms.planning.domain.entities.Session;
import ecms.planning.domain.policies.SchedulingPolicy;
import ecms.planning.domain.valueobjects.Allocation;
import java.util.*;

public interface PlanningStore {
  Event lockEvent(UUID id);

  Event event(UUID id);

  Session session(UUID eid, UUID sid);

  List<Session> programme(UUID eid);

  void save(Event event);

  void save(Session session);

  void updateSpeakers(UUID sessionId, List<UUID> previous, List<UUID> next);

  void lockAllocations(List<UUID> rooms, List<UUID> speakers);

  SchedulingPolicy.Facts facts(Session session, Allocation proposed, List<UUID> speakers);

  int roomCapacity(UUID room);

  void replaceStaff(UUID eid, List<UUID> users);

  boolean assigned(UUID eid, UUID user);

  boolean activeReferences(UUID user);
}
