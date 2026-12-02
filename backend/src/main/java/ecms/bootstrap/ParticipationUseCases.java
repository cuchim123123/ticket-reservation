package ecms.bootstrap;

import ecms.infrastructure.ProjectionSql;
import ecms.modules.participation.application.ActorAccess;
import ecms.modules.participation.application.PlanningFacts;
import ecms.modules.participation.application.SessionAdmissionFacts;
import ecms.modules.participation.application.commands.cancelregistration.CancelRegistrationHandler;
import ecms.modules.participation.application.commands.cancelreservation.CancelReservationHandler;
import ecms.modules.participation.application.commands.checkinevent.CheckInEventHandler;
import ecms.modules.participation.application.commands.checkinsession.CheckInSessionHandler;
import ecms.modules.participation.application.commands.joineventwaitlist.JoinEventWaitlistHandler;
import ecms.modules.participation.application.commands.joinsessionwaitlist.JoinSessionWaitlistHandler;
import ecms.modules.participation.application.commands.leaveeventwaitlist.LeaveEventWaitlistHandler;
import ecms.modules.participation.application.commands.leavesessionwaitlist.LeaveSessionWaitlistHandler;
import ecms.modules.participation.application.commands.registerforevent.RegisterForEventHandler;
import ecms.modules.participation.application.commands.reservesession.ReserveSessionHandler;
import ecms.modules.participation.application.ports.dao.WaitlistDao;
import ecms.modules.participation.application.ports.repositories.AttendanceRepository;
import ecms.modules.participation.application.ports.repositories.RegistrationRepository;
import ecms.modules.participation.application.ports.repositories.ReservationRepository;
import ecms.modules.participation.application.ports.repositories.WaitlistRepository;
import ecms.modules.participation.application.queries.eventparticipants.EventParticipantsQueryHandler;
import ecms.modules.participation.application.queries.eventreport.EventReportQueryHandler;
import ecms.modules.participation.application.queries.eventwaitlistcounts.EventWaitlistCountsQueryHandler;
import ecms.modules.participation.application.queries.myparticipation.MyParticipationQueryHandler;
import ecms.modules.participation.application.queries.myregistration.MyRegistrationQueryHandler;
import ecms.modules.participation.application.queries.myregistrations.MyRegistrationsQueryHandler;
import ecms.modules.participation.application.queries.myreservations.MyReservationsQueryHandler;
import ecms.modules.participation.application.queries.participantregistrations.ParticipantRegistrationsQueryHandler;
import ecms.modules.participation.application.queries.participantreservations.ParticipantReservationsQueryHandler;
import ecms.modules.participation.infrastructure.persistence.dao.JdbcWaitlistDao;
import ecms.modules.participation.infrastructure.persistence.repositories.JdbcWaitlists;
import ecms.shared.TransactionRunner;
import java.time.*;
import java.util.*;
import java.util.function.Supplier;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration(proxyBeanMethods = false)
class ParticipationUseCases {
  @Bean
  RegisterForEventHandler registerForEventHandler(
      RegistrationRepository registrations,
      PlanningFacts planning,
      ecms.modules.participation.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock,
      Supplier<String> codes,
      WaitlistRepository waitlists) {
    return new RegisterForEventHandler(
        registrations, planning, actors, tx, clock, codes, waitlists);
  }

  @Bean
  CancelRegistrationHandler cancelRegistrationHandler(
      RegistrationRepository registrations,
      ReservationRepository reservations,
      AttendanceRepository attendances,
      PlanningFacts planning,
      ecms.modules.participation.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    return new CancelRegistrationHandler(
        registrations, reservations, attendances, planning, actors, tx, clock);
  }

  @Bean
  ReserveSessionHandler reserveSessionHandler(
      SessionAdmissionFacts admissionFacts,
      WaitlistRepository waitlists,
      ReservationRepository reservations,
      PlanningFacts planning,
      ecms.modules.participation.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    return new ReserveSessionHandler(
        admissionFacts, waitlists, reservations, planning, actors, tx, clock);
  }

  @Bean
  CancelReservationHandler cancelReservationHandler(
      RegistrationRepository registrations,
      ReservationRepository reservations,
      AttendanceRepository attendances,
      PlanningFacts planning,
      ecms.modules.participation.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    return new CancelReservationHandler(
        registrations, reservations, attendances, planning, actors, tx, clock);
  }

  @Bean
  CheckInEventHandler checkInEventHandler(
      RegistrationRepository registrations,
      AttendanceRepository attendances,
      PlanningFacts planning,
      ecms.modules.participation.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    return new CheckInEventHandler(registrations, attendances, planning, actors, tx, clock);
  }

  @Bean
  CheckInSessionHandler checkInSessionHandler(
      RegistrationRepository registrations,
      ReservationRepository reservations,
      AttendanceRepository attendances,
      PlanningFacts planning,
      ecms.modules.participation.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    return new CheckInSessionHandler(
        registrations, reservations, attendances, planning, actors, tx, clock);
  }

  @Bean
  EventParticipantsQueryHandler eventParticipantsQueryHandler(
      ecms.modules.participation.application.ports.dao.OperationsDao dao) {
    return new EventParticipantsQueryHandler(dao);
  }

  @Bean
  ParticipantRegistrationsQueryHandler participantRegistrationsQueryHandler(
      ecms.modules.participation.application.ports.dao.OperationsDao dao) {
    return new ParticipantRegistrationsQueryHandler(dao);
  }

  @Bean
  ParticipantReservationsQueryHandler participantReservationsQueryHandler(
      ecms.modules.participation.application.ports.dao.OperationsDao dao) {
    return new ParticipantReservationsQueryHandler(dao);
  }

  @Bean
  EventReportQueryHandler eventReportQueryHandler(
      ecms.modules.participation.application.ports.dao.OperationsDao dao) {
    return new EventReportQueryHandler(dao);
  }

  @Bean
  MyParticipationQueryHandler myParticipationQueryHandler(
      ecms.modules.participation.application.ports.dao.PersonalDao dao) {
    return new MyParticipationQueryHandler(dao);
  }

  @Bean
  MyRegistrationsQueryHandler myRegistrationsQueryHandler(
      ecms.modules.participation.application.ports.dao.PersonalDao dao) {
    return new MyRegistrationsQueryHandler(dao);
  }

  @Bean
  MyRegistrationQueryHandler myRegistrationQueryHandler(
      ecms.modules.participation.application.ports.dao.PersonalDao dao) {
    return new MyRegistrationQueryHandler(dao);
  }

  @Bean
  MyReservationsQueryHandler myReservationsQueryHandler(
      ecms.modules.participation.application.ports.dao.PersonalDao dao) {
    return new MyReservationsQueryHandler(dao);
  }

  @Bean
  JoinEventWaitlistHandler joinEventWaitlistHandler(
      ActorAccess actors,
      PlanningFacts planning,
      RegistrationRepository registrations,
      WaitlistRepository waitlists,
      TransactionRunner tx,
      Clock clock) {
    return new JoinEventWaitlistHandler(actors, planning, registrations, waitlists, tx, clock);
  }

  @Bean
  JoinSessionWaitlistHandler joinSessionWaitlistHandler(
      ActorAccess actors,
      PlanningFacts planning,
      SessionAdmissionFacts admission,
      WaitlistRepository waitlists,
      TransactionRunner tx,
      Clock clock) {
    return new JoinSessionWaitlistHandler(actors, planning, admission, waitlists, tx, clock);
  }

  @Bean
  LeaveEventWaitlistHandler leaveEventWaitlistHandler(
      ActorAccess actors,
      PlanningFacts planning,
      WaitlistRepository waitlists,
      TransactionRunner tx) {
    return new LeaveEventWaitlistHandler(actors, planning, waitlists, tx);
  }

  @Bean
  LeaveSessionWaitlistHandler leaveSessionWaitlistHandler(
      ActorAccess actors,
      PlanningFacts planning,
      WaitlistRepository waitlists,
      TransactionRunner tx) {
    return new LeaveSessionWaitlistHandler(actors, planning, waitlists, tx);
  }

  @Bean
  EventWaitlistCountsQueryHandler eventWaitlistCountsQueryHandler(WaitlistDao dao, Clock clock) {
    return new EventWaitlistCountsQueryHandler(dao, clock);
  }

  @Bean
  SessionAdmissionFacts sessionAdmissionFacts(
      RegistrationRepository registrations, ReservationRepository reservations) {
    return new SessionAdmissionFacts(registrations, reservations);
  }

  @Bean
  WaitlistRepository waitlists(JdbcTemplate jdbc) {
    return new JdbcWaitlists(jdbc);
  }

  @Bean
  WaitlistDao waitlistDao(ProjectionSql sql) {
    return new JdbcWaitlistDao(sql);
  }
}
