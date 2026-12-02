package ecms.modules.planning.application.ports.dao;

import ecms.modules.planning.application.readmodel.EventDataView;
import ecms.modules.planning.application.readmodel.OwnerSessionView;
import ecms.modules.planning.application.readmodel.UserView;
import ecms.modules.planning.application.readmodel.WorkspaceView;
import ecms.shared.EventSummaryView;
import ecms.shared.Page;
import ecms.shared.Principal;
import ecms.shared.ReadOptions;
import java.time.*;
import java.util.*;

public interface ProgrammeDao {
  Page<EventSummaryView> browseEvents(Principal viewer, ReadOptions options);

  Page<EventSummaryView> ownedEvents(Principal actor, ReadOptions options);

  Page<EventSummaryView> assignedEvents(Principal actor, ReadOptions options);

  EventSummaryView publicEvent(Principal viewer, UUID eid);

  EventDataView publicAgenda(Principal viewer, UUID eid);

  WorkspaceView eventWorkspace(Principal actor, UUID eid);

  Page<OwnerSessionView> ownedSessions(Principal actor, UUID eid, ReadOptions options);

  OwnerSessionView ownedSession(Principal actor, UUID eid, UUID sid);

  Page<UserView> assignedStaff(Principal actor, UUID eid, ReadOptions options);

  Page<UserView> eligibleStaff(Principal actor, UUID eid, ReadOptions options);

  EventDataView deskEvent(Principal actor, UUID eid);
}
