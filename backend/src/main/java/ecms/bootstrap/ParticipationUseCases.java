package ecms.bootstrap;

import ecms.infrastructure.ProjectionSql;
import ecms.participation.application.ActorAccess;
import ecms.participation.application.PlanningFacts;
import ecms.participation.application.SessionAdmissionFacts;
import ecms.participation.application.commands.cancelregistration.CancelRegistrationHandler;
import ecms.participation.application.commands.cancelreservation.CancelReservationHandler;
import ecms.participation.application.commands.checkinevent.CheckInEventHandler;
import ecms.participation.application.commands.checkinsession.CheckInSessionHandler;
import ecms.participation.application.commands.joineventwaitlist.JoinEventWaitlistHandler;
import ecms.participation.application.commands.joinsessionwaitlist.JoinSessionWaitlistHandler;
import ecms.participation.application.commands.leaveeventwaitlist.LeaveEventWaitlistHandler;
import ecms.participation.application.commands.leavesessionwaitlist.LeaveSessionWaitlistHandler;
import ecms.participation.application.commands.registerforevent.RegisterForEventHandler;
import ecms.participation.application.commands.reservesession.ReserveSessionHandler;
import ecms.participation.application.ports.dao.WaitlistDao;
import ecms.participation.application.ports.repositories.AttendanceRepository;
import ecms.participation.application.ports.repositories.RegistrationRepository;
import ecms.participation.application.ports.repositories.ReservationRepository;
import ecms.participation.application.ports.repositories.WaitlistRepository;
import ecms.participation.application.queries.eventparticipants.EventParticipantsQueryHandler;
import ecms.participation.application.queries.eventreport.EventReportQueryHandler;
import ecms.participation.application.queries.eventwaitlistcounts.EventWaitlistCountsQueryHandler;
import ecms.participation.application.queries.myparticipation.MyParticipationQueryHandler;
import ecms.participation.application.queries.myregistration.MyRegistrationQueryHandler;
import ecms.participation.application.queries.myregistrations.MyRegistrationsQueryHandler;
import ecms.participation.application.queries.myreservations.MyReservationsQueryHandler;
import ecms.participation.application.queries.participantregistrations.ParticipantRegistrationsQueryHandler;
import ecms.participation.application.queries.participantreservations.ParticipantReservationsQueryHandler;
import ecms.participation.infrastructure.persistence.dao.JdbcWaitlistDao;
import ecms.participation.infrastructure.persistence.repositories.JdbcWaitlists;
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
      ecms.participation.application.ActorAccess actors,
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
      ecms.participation.application.ActorAccess actors,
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
      ecms.participation.application.ActorAccess actors,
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
      ecms.participation.application.ActorAccess actors,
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
      ecms.participation.application.ActorAccess actors,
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
      ecms.participation.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    return new CheckInSessionHandler(
        registrations, reservations, attendances, planning, actors, tx, clock);
  }

  @Bean
  EventParticipantsQueryHandler eventParticipantsQueryHandler(
      ecms.participation.application.ports.dao.OperationsDao dao) {
    return new EventParticipantsQueryHandler(dao);
  }

  @Bean
  ParticipantRegistrationsQueryHandler participantRegistrationsQueryHandler(
      ecms.participation.application.ports.dao.OperationsDao dao) {
    return new ParticipantRegistrationsQueryHandler(dao);
  }

  @Bean
  ParticipantReservationsQueryHandler participantReservationsQueryHandler(
      ecms.participation.application.ports.dao.OperationsDao dao) {
    return new ParticipantReservationsQueryHandler(dao);
  }

  @Bean
  EventReportQueryHandler eventReportQueryHandler(
      ecms.participation.application.ports.dao.OperationsDao dao) {
    return new EventReportQueryHandler(dao);
  }

  @Bean
  MyParticipationQueryHandler myParticipationQueryHandler(
      ecms.participation.application.ports.dao.PersonalDao dao) {
    return new MyParticipationQueryHandler(dao);
  }

  @Bean
  MyRegistrationsQueryHandler myRegistrationsQueryHandler(
      ecms.participation.application.ports.dao.PersonalDao dao) {
    return new MyRegistrationsQueryHandler(dao);
  }

  @Bean
  MyRegistrationQueryHandler myRegistrationQueryHandler(
      ecms.participation.application.ports.dao.PersonalDao dao) {
    return new MyRegistrationQueryHandler(dao);
  }

  @Bean
  MyReservationsQueryHandler myReservationsQueryHandler(
      ecms.participation.application.ports.dao.PersonalDao dao) {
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
