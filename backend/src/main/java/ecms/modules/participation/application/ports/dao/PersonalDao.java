package ecms.modules.participation.application.ports.dao;

import ecms.modules.participation.application.readmodel.MyDataView;
import ecms.modules.participation.application.readmodel.RegistrationDetailView;
import ecms.modules.participation.application.readmodel.ReservationDetailView;
import ecms.shared.Page;
import ecms.shared.Principal;
import ecms.shared.ReadOptions;
import java.time.*;
import java.util.*;

public interface PersonalDao {
  MyDataView myParticipation(Principal actor);

  Page<RegistrationDetailView> myRegistrations(Principal actor, ReadOptions options);

  RegistrationDetailView myRegistration(Principal actor, UUID rid);

  Page<ReservationDetailView> myReservations(Principal actor, ReadOptions options);
}
