package ecms.bootstrap;

import ecms.infrastructure.ProjectionSql;
import ecms.planning.application.ActorAccess;
import ecms.planning.application.ParticipationImpact;
import ecms.planning.application.commands.assigneventstaff.AssignEventStaffHandler;
import ecms.planning.application.commands.assignsessionspeakers.AssignSessionSpeakersHandler;
import ecms.planning.application.commands.cancelevent.CancelEventHandler;
import ecms.planning.application.commands.cancelsession.CancelSessionHandler;
import ecms.planning.application.commands.completeevent.CompleteEventHandler;
import ecms.planning.application.commands.createevent.CreateEventHandler;
import ecms.planning.application.commands.createroom.CreateRoomHandler;
import ecms.planning.application.commands.createsession.CreateSessionHandler;
import ecms.planning.application.commands.createspeaker.CreateSpeakerHandler;
import ecms.planning.application.commands.createvenue.CreateVenueHandler;
import ecms.planning.application.commands.publishevent.PublishEventHandler;
import ecms.planning.application.commands.removeeventcover.RemoveEventCoverHandler;
import ecms.planning.application.commands.replaceeventcover.ReplaceEventCoverHandler;
import ecms.planning.application.commands.schedulesession.ScheduleSessionHandler;
import ecms.planning.application.commands.startevent.StartEventHandler;
import ecms.planning.application.commands.updateevent.UpdateEventHandler;
import ecms.planning.application.commands.updateroom.UpdateRoomHandler;
import ecms.planning.application.commands.updatesession.UpdateSessionHandler;
import ecms.planning.application.commands.updatespeaker.UpdateSpeakerHandler;
import ecms.planning.application.commands.updatevenue.UpdateVenueHandler;
import ecms.planning.application.ports.dao.EventCoverDao;
import ecms.planning.application.ports.dao.OrganizerCalendarDao;
import ecms.planning.application.ports.repositories.CatalogStore;
import ecms.planning.application.ports.repositories.EventCoverRepository;
import ecms.planning.application.ports.repositories.PlanningStore;
import ecms.planning.application.queries.assignedevents.AssignedEventsQueryHandler;
import ecms.planning.application.queries.assignedstaff.AssignedStaffQueryHandler;
import ecms.planning.application.queries.browseevents.BrowseEventsQueryHandler;
import ecms.planning.application.queries.deskevent.DeskEventQueryHandler;
import ecms.planning.application.queries.eligiblestaff.EligibleStaffQueryHandler;
import ecms.planning.application.queries.eventworkspace.EventWorkspaceQueryHandler;
import ecms.planning.application.queries.geteventcover.GetEventCoverQueryHandler;
import ecms.planning.application.queries.getroom.GetRoomQueryHandler;
import ecms.planning.application.queries.getspeaker.GetSpeakerQueryHandler;
import ecms.planning.application.queries.getvenue.GetVenueQueryHandler;
import ecms.planning.application.queries.listrooms.ListRoomsQueryHandler;
import ecms.planning.application.queries.listspeakers.ListSpeakersQueryHandler;
import ecms.planning.application.queries.listvenues.ListVenuesQueryHandler;
import ecms.planning.application.queries.organizercalendar.OrganizerCalendarQueryHandler;
import ecms.planning.application.queries.ownedevents.OwnedEventsQueryHandler;
import ecms.planning.application.queries.ownedsession.OwnedSessionQueryHandler;
import ecms.planning.application.queries.ownedsessions.OwnedSessionsQueryHandler;
import ecms.planning.application.queries.publicagenda.PublicAgendaQueryHandler;
import ecms.planning.application.queries.publicevent.PublicEventQueryHandler;
import ecms.planning.domain.policies.SchedulingPolicy;
import ecms.planning.infrastructure.persistence.dao.JdbcOrganizerCalendarDao;
import ecms.planning.infrastructure.persistence.repositories.JdbcEventCovers;
import ecms.shared.TransactionRunner;
import java.time.*;
import java.util.*;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration(proxyBeanMethods = false)
class PlanningUseCases {
  @Bean
  PublishEventHandler publishEventHandler(
      PlanningStore store,
      ecms.planning.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock,
      SchedulingPolicy policy,
      ecms.planning.application.EventLifecycleObserver observer) {
    return new PublishEventHandler(store, actors, tx, clock, policy, observer);
  }

  @Bean
  StartEventHandler startEventHandler(
      PlanningStore store,
      ecms.planning.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock,
      ecms.planning.application.EventLifecycleObserver observer) {
    return new StartEventHandler(store, actors, tx, clock, observer);
  }

  @Bean
  CompleteEventHandler completeEventHandler(
      PlanningStore store,
      ecms.planning.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    return new CompleteEventHandler(store, actors, tx, clock);
  }

  @Bean
  CancelEventHandler cancelEventHandler(
      PlanningStore store,
      ecms.planning.application.ActorAccess actors,
      ParticipationImpact impact,
      TransactionRunner tx,
      Clock clock,
      ecms.planning.application.EventLifecycleObserver observer) {
    return new CancelEventHandler(store, actors, impact, tx, clock, observer);
  }

  @Bean
  CreateEventHandler createEventHandler(
      PlanningStore store, ecms.planning.application.ActorAccess actors, TransactionRunner tx) {
    return new CreateEventHandler(store, actors, tx);
  }

  @Bean
  UpdateEventHandler updateEventHandler(
      PlanningStore store,
      ecms.planning.application.ActorAccess actors,
      ParticipationImpact impact,
      TransactionRunner tx,
      Clock clock,
      ecms.planning.application.EventLifecycleObserver observer) {
    return new UpdateEventHandler(store, actors, impact, tx, clock, observer);
  }

  @Bean
  AssignEventStaffHandler assignEventStaffHandler(
      PlanningStore store, ecms.planning.application.ActorAccess actors, TransactionRunner tx) {
    return new AssignEventStaffHandler(store, actors, tx);
  }

  @Bean
  CreateSessionHandler createSessionHandler(
      PlanningStore store,
      ecms.planning.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    return new CreateSessionHandler(store, actors, tx, clock);
  }

  @Bean
  UpdateSessionHandler updateSessionHandler(
      PlanningStore store,
      ecms.planning.application.ActorAccess actors,
      ParticipationImpact impact,
      TransactionRunner tx,
      Clock clock) {
    return new UpdateSessionHandler(store, actors, impact, tx, clock);
  }

  @Bean
  ScheduleSessionHandler scheduleSessionHandler(
      PlanningStore store,
      ecms.planning.application.ActorAccess actors,
      ParticipationImpact impact,
      TransactionRunner tx,
      Clock clock,
      SchedulingPolicy policy) {
    return new ScheduleSessionHandler(store, actors, impact, tx, clock, policy);
  }

  @Bean
  AssignSessionSpeakersHandler assignSessionSpeakersHandler(
      PlanningStore store,
      ecms.planning.application.ActorAccess actors,
      ParticipationImpact impact,
      TransactionRunner tx,
      Clock clock,
      SchedulingPolicy policy) {
    return new AssignSessionSpeakersHandler(store, actors, impact, tx, clock, policy);
  }

  @Bean
  CancelSessionHandler cancelSessionHandler(
      PlanningStore store,
      ecms.planning.application.ActorAccess actors,
      ParticipationImpact impact,
      TransactionRunner tx,
      Clock clock) {
    return new CancelSessionHandler(store, actors, impact, tx, clock);
  }

  @Bean
  CreateRoomHandler createRoomHandler(
      ecms.planning.application.ActorAccess actors,
      CatalogStore store,
      TransactionRunner tx,
      Clock clock) {
    return new CreateRoomHandler(actors, store, tx, clock);
  }

  @Bean
  UpdateRoomHandler updateRoomHandler(
      ecms.planning.application.ActorAccess actors,
      CatalogStore store,
      TransactionRunner tx,
      Clock clock) {
    return new UpdateRoomHandler(actors, store, tx, clock);
  }

  @Bean
  CreateVenueHandler createVenueHandler(
      ecms.planning.application.ActorAccess actors, CatalogStore store, TransactionRunner tx) {
    return new CreateVenueHandler(actors, store, tx);
  }

  @Bean
  UpdateVenueHandler updateVenueHandler(
      ecms.planning.application.ActorAccess actors, CatalogStore store, TransactionRunner tx) {
    return new UpdateVenueHandler(actors, store, tx);
  }

  @Bean
  CreateSpeakerHandler createSpeakerHandler(
      ecms.planning.application.ActorAccess actors,
      CatalogStore store,
      TransactionRunner tx,
      Clock clock) {
    return new CreateSpeakerHandler(actors, store, tx, clock);
  }

  @Bean
  UpdateSpeakerHandler updateSpeakerHandler(
      ecms.planning.application.ActorAccess actors,
      CatalogStore store,
      TransactionRunner tx,
      Clock clock) {
    return new UpdateSpeakerHandler(actors, store, tx, clock);
  }

  @Bean
  ListVenuesQueryHandler listVenuesQueryHandler(
      ecms.planning.application.ports.dao.CatalogueDao dao) {
    return new ListVenuesQueryHandler(dao);
  }

  @Bean
  GetVenueQueryHandler getVenueQueryHandler(ecms.planning.application.ports.dao.CatalogueDao dao) {
    return new GetVenueQueryHandler(dao);
  }

  @Bean
  ListRoomsQueryHandler listRoomsQueryHandler(
      ecms.planning.application.ports.dao.CatalogueDao dao) {
    return new ListRoomsQueryHandler(dao);
  }

  @Bean
  GetRoomQueryHandler getRoomQueryHandler(ecms.planning.application.ports.dao.CatalogueDao dao) {
    return new GetRoomQueryHandler(dao);
  }

  @Bean
  ListSpeakersQueryHandler listSpeakersQueryHandler(
      ecms.planning.application.ports.dao.CatalogueDao dao) {
    return new ListSpeakersQueryHandler(dao);
  }

  @Bean
  GetSpeakerQueryHandler getSpeakerQueryHandler(
      ecms.planning.application.ports.dao.CatalogueDao dao) {
    return new GetSpeakerQueryHandler(dao);
  }

  @Bean
  BrowseEventsQueryHandler browseEventsQueryHandler(
      ecms.planning.application.ports.dao.ProgrammeDao dao) {
    return new BrowseEventsQueryHandler(dao);
  }

  @Bean
  OwnedEventsQueryHandler ownedEventsQueryHandler(
      ecms.planning.application.ports.dao.ProgrammeDao dao) {
    return new OwnedEventsQueryHandler(dao);
  }

  @Bean
  AssignedEventsQueryHandler assignedEventsQueryHandler(
      ecms.planning.application.ports.dao.ProgrammeDao dao) {
    return new AssignedEventsQueryHandler(dao);
  }

  @Bean
  PublicEventQueryHandler publicEventQueryHandler(
      ecms.planning.application.ports.dao.ProgrammeDao dao) {
    return new PublicEventQueryHandler(dao);
  }

  @Bean
  PublicAgendaQueryHandler publicAgendaQueryHandler(
      ecms.planning.application.ports.dao.ProgrammeDao dao) {
    return new PublicAgendaQueryHandler(dao);
  }

  @Bean
  EventWorkspaceQueryHandler eventWorkspaceQueryHandler(
      ecms.planning.application.ports.dao.ProgrammeDao dao) {
    return new EventWorkspaceQueryHandler(dao);
  }

  @Bean
  OwnedSessionsQueryHandler ownedSessionsQueryHandler(
      ecms.planning.application.ports.dao.ProgrammeDao dao) {
    return new OwnedSessionsQueryHandler(dao);
  }

  @Bean
  OwnedSessionQueryHandler ownedSessionQueryHandler(
      ecms.planning.application.ports.dao.ProgrammeDao dao) {
    return new OwnedSessionQueryHandler(dao);
  }

  @Bean
  AssignedStaffQueryHandler assignedStaffQueryHandler(
      ecms.planning.application.ports.dao.ProgrammeDao dao) {
    return new AssignedStaffQueryHandler(dao);
  }

  @Bean
  EligibleStaffQueryHandler eligibleStaffQueryHandler(
      ecms.planning.application.ports.dao.ProgrammeDao dao) {
    return new EligibleStaffQueryHandler(dao);
  }

  @Bean
  DeskEventQueryHandler deskEventQueryHandler(
      ecms.planning.application.ports.dao.ProgrammeDao dao) {
    return new DeskEventQueryHandler(dao);
  }

  @Bean
  ReplaceEventCoverHandler replaceEventCoverHandler(
      ActorAccess actors,
      PlanningStore events,
      EventCoverRepository covers,
      TransactionRunner tx,
      Clock clock) {
    return new ReplaceEventCoverHandler(actors, events, covers, tx, clock);
  }

  @Bean
  RemoveEventCoverHandler removeEventCoverHandler(
      ActorAccess actors,
      PlanningStore events,
      EventCoverRepository covers,
      TransactionRunner tx,
      Clock clock) {
    return new RemoveEventCoverHandler(actors, events, covers, tx, clock);
  }

  @Bean
  GetEventCoverQueryHandler getEventCoverQueryHandler(EventCoverDao covers) {
    return new GetEventCoverQueryHandler(covers);
  }

  @Bean
  JdbcEventCovers eventCovers(JdbcTemplate jdbc) {
    return new JdbcEventCovers(jdbc);
  }

  @Bean
  OrganizerCalendarDao organizerCalendarDao(ProjectionSql sql) {
    return new JdbcOrganizerCalendarDao(sql);
  }

  @Bean
  OrganizerCalendarQueryHandler organizerCalendar(OrganizerCalendarDao dao) {
    return new OrganizerCalendarQueryHandler(dao);
  }
}
