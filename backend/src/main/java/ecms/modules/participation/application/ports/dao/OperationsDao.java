package ecms.modules.participation.application.ports.dao;

import ecms.modules.participation.application.readmodel.OperatorRegistrationView;
import ecms.modules.participation.application.readmodel.ParticipantsView;
import ecms.modules.participation.application.readmodel.ReportView;
import ecms.modules.participation.application.readmodel.ReservationDetailView;
import ecms.shared.Page;
import ecms.shared.Principal;
import ecms.shared.ReadOptions;
import java.time.*;
import java.util.*;

public interface OperationsDao {
  ParticipantsView eventParticipants(Principal actor, UUID eid);

  Page<OperatorRegistrationView> participantRegistrations(
      Principal actor, UUID eid, ReadOptions options);

  Page<ReservationDetailView> participantReservations(
      Principal actor, UUID eid, UUID sid, ReadOptions options);

  ReportView eventReport(Principal actor, UUID eid);
}
