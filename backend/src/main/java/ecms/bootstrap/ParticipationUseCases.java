package ecms.bootstrap;

import ecms.participation.application.PlanningFacts;
import ecms.participation.application.commands.addbookmark.AddBookmarkHandler;
import ecms.participation.application.commands.cancelregistration.CancelRegistrationHandler;
import ecms.participation.application.commands.cancelreservation.CancelReservationHandler;
import ecms.participation.application.commands.checkinevent.CheckInEventHandler;
import ecms.participation.application.commands.checkinsession.CheckInSessionHandler;
import ecms.participation.application.commands.readnotification.ReadNotificationHandler;
import ecms.participation.application.commands.registerforevent.RegisterForEventHandler;
import ecms.participation.application.commands.removebookmark.RemoveBookmarkHandler;
import ecms.participation.application.commands.reservesession.ReserveSessionHandler;
import ecms.participation.application.ports.repositories.AttendanceRepository;
import ecms.participation.application.ports.repositories.PersonalRepository;
import ecms.participation.application.ports.repositories.RegistrationRepository;
import ecms.participation.application.ports.repositories.ReservationRepository;
import ecms.participation.application.queries.eventparticipants.EventParticipantsQueryHandler;
import ecms.participation.application.queries.eventreport.EventReportQueryHandler;
import ecms.participation.application.queries.myagenda.MyAgendaQueryHandler;
import ecms.participation.application.queries.mynotifications.MyNotificationsQueryHandler;
import ecms.participation.application.queries.myparticipation.MyParticipationQueryHandler;
import ecms.participation.application.queries.myregistration.MyRegistrationQueryHandler;
import ecms.participation.application.queries.myregistrations.MyRegistrationsQueryHandler;
import ecms.participation.application.queries.myreservations.MyReservationsQueryHandler;
import ecms.participation.application.queries.participantregistrations.ParticipantRegistrationsQueryHandler;
import ecms.participation.application.queries.participantreservations.ParticipantReservationsQueryHandler;
import ecms.shared.TransactionRunner;
import java.time.*;
import java.util.*;
import java.util.function.Supplier;
import org.springframework.context.annotation.*;

@Configuration(proxyBeanMethods = false)
class ParticipationUseCases {
  @Bean
  RegisterForEventHandler registerForEventHandler(
      RegistrationRepository registrations,
      PersonalRepository personals,
      PlanningFacts planning,
      ecms.participation.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock,
      Supplier<String> codes) {
    return new RegisterForEventHandler(
        registrations, personals, planning, actors, tx, clock, codes);
  }

  @Bean
  CancelRegistrationHandler cancelRegistrationHandler(
      RegistrationRepository registrations,
      ReservationRepository reservations,
      AttendanceRepository attendances,
      PersonalRepository personals,
      PlanningFacts planning,
      ecms.participation.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    return new CancelRegistrationHandler(
        registrations, reservations, attendances, personals, planning, actors, tx, clock);
  }

  @Bean
  ReserveSessionHandler reserveSessionHandler(
      RegistrationRepository registrations,
      ReservationRepository reservations,
      PersonalRepository personals,
      PlanningFacts planning,
      ecms.participation.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    return new ReserveSessionHandler(
        registrations, reservations, personals, planning, actors, tx, clock);
  }

  @Bean
  CancelReservationHandler cancelReservationHandler(
      RegistrationRepository registrations,
      ReservationRepository reservations,
      AttendanceRepository attendances,
      PersonalRepository personals,
      PlanningFacts planning,
      ecms.participation.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    return new CancelReservationHandler(
        registrations, reservations, attendances, personals, planning, actors, tx, clock);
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
  AddBookmarkHandler addBookmarkHandler(
      RegistrationRepository registrations,
      PersonalRepository personals,
      PlanningFacts planning,
      ecms.participation.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    return new AddBookmarkHandler(registrations, personals, planning, actors, tx, clock);
  }

  @Bean
  RemoveBookmarkHandler removeBookmarkHandler(
      RegistrationRepository registrations,
      PersonalRepository personals,
      PlanningFacts planning,
      ecms.participation.application.ActorAccess actors,
      TransactionRunner tx) {
    return new RemoveBookmarkHandler(registrations, personals, planning, actors, tx);
  }

  @Bean
  ReadNotificationHandler readNotificationHandler(
      PersonalRepository personals,
      ecms.participation.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    return new ReadNotificationHandler(personals, actors, tx, clock);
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
  MyAgendaQueryHandler myAgendaQueryHandler(
      ecms.participation.application.ports.dao.PersonalDao dao) {
    return new MyAgendaQueryHandler(dao);
  }

  @Bean
  MyNotificationsQueryHandler myNotificationsQueryHandler(
      ecms.participation.application.ports.dao.PersonalDao dao) {
    return new MyNotificationsQueryHandler(dao);
  }
}
