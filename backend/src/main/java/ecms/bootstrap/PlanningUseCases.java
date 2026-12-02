package ecms.bootstrap;

import ecms.infrastructure.ProjectionSql;
import ecms.modules.planning.application.ActorAccess;
import ecms.modules.planning.application.ParticipationImpact;
import ecms.modules.planning.application.commands.assigneventstaff.AssignEventStaffHandler;
import ecms.modules.planning.application.commands.assignsessionspeakers.AssignSessionSpeakersHandler;
import ecms.modules.planning.application.commands.cancelevent.CancelEventHandler;
import ecms.modules.planning.application.commands.cancelsession.CancelSessionHandler;
import ecms.modules.planning.application.commands.completeevent.CompleteEventHandler;
import ecms.modules.planning.application.commands.createevent.CreateEventHandler;
import ecms.modules.planning.application.commands.createroom.CreateRoomHandler;
import ecms.modules.planning.application.commands.createsession.CreateSessionHandler;
import ecms.modules.planning.application.commands.createspeaker.CreateSpeakerHandler;
import ecms.modules.planning.application.commands.createvenue.CreateVenueHandler;
import ecms.modules.planning.application.commands.publishevent.PublishEventHandler;
import ecms.modules.planning.application.commands.removeeventcover.RemoveEventCoverHandler;
import ecms.modules.planning.application.commands.replaceeventcover.ReplaceEventCoverHandler;
import ecms.modules.planning.application.commands.schedulesession.ScheduleSessionHandler;
import ecms.modules.planning.application.commands.startevent.StartEventHandler;
import ecms.modules.planning.application.commands.updateevent.UpdateEventHandler;
import ecms.modules.planning.application.commands.updateroom.UpdateRoomHandler;
import ecms.modules.planning.application.commands.updatesession.UpdateSessionHandler;
import ecms.modules.planning.application.commands.updatespeaker.UpdateSpeakerHandler;
import ecms.modules.planning.application.commands.updatevenue.UpdateVenueHandler;
import ecms.modules.planning.application.ports.dao.EventCoverDao;
import ecms.modules.planning.application.ports.dao.OrganizerCalendarDao;
import ecms.modules.planning.application.ports.repositories.CatalogStore;
import ecms.modules.planning.application.ports.repositories.EventCoverRepository;
import ecms.modules.planning.application.ports.repositories.PlanningStore;
import ecms.modules.planning.application.queries.assignedevents.AssignedEventsQueryHandler;
import ecms.modules.planning.application.queries.assignedstaff.AssignedStaffQueryHandler;
import ecms.modules.planning.application.queries.browseevents.BrowseEventsQueryHandler;
import ecms.modules.planning.application.queries.deskevent.DeskEventQueryHandler;
import ecms.modules.planning.application.queries.eligiblestaff.EligibleStaffQueryHandler;
import ecms.modules.planning.application.queries.eventworkspace.EventWorkspaceQueryHandler;
import ecms.modules.planning.application.queries.geteventcover.GetEventCoverQueryHandler;
import ecms.modules.planning.application.queries.getroom.GetRoomQueryHandler;
import ecms.modules.planning.application.queries.getspeaker.GetSpeakerQueryHandler;
import ecms.modules.planning.application.queries.getvenue.GetVenueQueryHandler;
import ecms.modules.planning.application.queries.listrooms.ListRoomsQueryHandler;
import ecms.modules.planning.application.queries.listspeakers.ListSpeakersQueryHandler;
import ecms.modules.planning.application.queries.listvenues.ListVenuesQueryHandler;
import ecms.modules.planning.application.queries.organizercalendar.OrganizerCalendarQueryHandler;
import ecms.modules.planning.application.queries.ownedevents.OwnedEventsQueryHandler;
import ecms.modules.planning.application.queries.ownedsession.OwnedSessionQueryHandler;
import ecms.modules.planning.application.queries.ownedsessions.OwnedSessionsQueryHandler;
import ecms.modules.planning.application.queries.publicagenda.PublicAgendaQueryHandler;
import ecms.modules.planning.application.queries.publicevent.PublicEventQueryHandler;
import ecms.modules.planning.domain.policies.SchedulingPolicy;
import ecms.modules.planning.infrastructure.persistence.dao.JdbcOrganizerCalendarDao;
import ecms.modules.planning.infrastructure.persistence.repositories.JdbcEventCovers;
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
      ecms.modules.planning.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock,
      SchedulingPolicy policy,
      ecms.modules.planning.application.EventLifecycleObserver observer) {
    return new PublishEventHandler(store, actors, tx, clock, policy, observer);
  }

  @Bean
  StartEventHandler startEventHandler(
      PlanningStore store,
      ecms.modules.planning.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock,
      ecms.modules.planning.application.EventLifecycleObserver observer) {
    return new StartEventHandler(store, actors, tx, clock, observer);
  }

  @Bean
  CompleteEventHandler completeEventHandler(
      PlanningStore store,
      ecms.modules.planning.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    return new CompleteEventHandler(store, actors, tx, clock);
  }

  @Bean
  CancelEventHandler cancelEventHandler(
      PlanningStore store,
      ecms.modules.planning.application.ActorAccess actors,
      ParticipationImpact impact,
      TransactionRunner tx,
      Clock clock,
      ecms.modules.planning.application.EventLifecycleObserver observer) {
    return new CancelEventHandler(store, actors, impact, tx, clock, observer);
  }

  @Bean
  CreateEventHandler createEventHandler(
      PlanningStore store, ecms.modules.planning.application.ActorAccess actors, TransactionRunner tx) {
    return new CreateEventHandler(store, actors, tx);
  }

  @Bean
  UpdateEventHandler updateEventHandler(
      PlanningStore store,
      ecms.modules.planning.application.ActorAccess actors,
      ParticipationImpact impact,
      TransactionRunner tx,
      Clock clock,
      ecms.modules.planning.application.EventLifecycleObserver observer) {
    return new UpdateEventHandler(store, actors, impact, tx, clock, observer);
  }

  @Bean
  AssignEventStaffHandler assignEventStaffHandler(
      PlanningStore store, ecms.modules.planning.application.ActorAccess actors, TransactionRunner tx) {
    return new AssignEventStaffHandler(store, actors, tx);
  }

  @Bean
  CreateSessionHandler createSessionHandler(
      PlanningStore store,
      ecms.modules.planning.application.ActorAccess actors,
      TransactionRunner tx,
      Clock clock) {
    return new CreateSessionHandler(store, actors, tx, clock);
  }

  @Bean
  UpdateSessionHandler updateSessionHandler(
      PlanningStore store,
      ecms.modules.planning.application.ActorAccess actors,
      ParticipationImpact impact,
      TransactionRunner tx,
      Clock clock) {
    return new UpdateSessionHandler(store, actors, impact, tx, clock);
  }

  @Bean
  ScheduleSessionHandler scheduleSessionHandler(
      PlanningStore store,
      ecms.modules.planning.application.ActorAccess actors,
      ParticipationImpact impact,
      TransactionRunner tx,
      Clock clock,
      SchedulingPolicy policy) {
    return new ScheduleSessionHandler(store, actors, impact, tx, clock, policy);
  }

  @Bean
  AssignSessionSpeakersHandler assignSessionSpeakersHandler(
      PlanningStore store,
      ecms.modules.planning.application.ActorAccess actors,
      ParticipationImpact impact,
      TransactionRunner tx,
      Clock clock,
      SchedulingPolicy policy) {
    return new AssignSessionSpeakersHandler(store, actors, impact, tx, clock, policy);
  }

  @Bean
  CancelSessionHandler cancelSessionHandler(
      PlanningStore store,
      ecms.modules.planning.application.ActorAccess actors,
      ParticipationImpact impact,
      TransactionRunner tx,
      Clock clock) {
    return new CancelSessionHandler(store, actors, impact, tx, clock);
  }

  @Bean
  CreateRoomHandler createRoomHandler(
      ecms.modules.planning.application.ActorAccess actors,
      CatalogStore store,
      TransactionRunner tx,
      Clock clock) {
    return new CreateRoomHandler(actors, store, tx, clock);
  }

  @Bean
  UpdateRoomHandler updateRoomHandler(
      ecms.modules.planning.application.ActorAccess actors,
      CatalogStore store,
      TransactionRunner tx,
      Clock clock) {
    return new UpdateRoomHandler(actors, store, tx, clock);
  }

  @Bean
  CreateVenueHandler createVenueHandler(
      ecms.modules.planning.application.ActorAccess actors, CatalogStore store, TransactionRunner tx) {
    return new CreateVenueHandler(actors, store, tx);
  }

  @Bean
  UpdateVenueHandler updateVenueHandler(
      ecms.modules.planning.application.ActorAccess actors, CatalogStore store, TransactionRunner tx) {
    return new UpdateVenueHandler(actors, store, tx);
  }

  @Bean
  CreateSpeakerHandler createSpeakerHandler(
      ecms.modules.planning.application.ActorAccess actors,
      CatalogStore store,
      TransactionRunner tx,
      Clock clock) {
    return new CreateSpeakerHandler(actors, store, tx, clock);
  }

  @Bean
  UpdateSpeakerHandler updateSpeakerHandler(
      ecms.modules.planning.application.ActorAccess actors,
      CatalogStore store,
      TransactionRunner tx,
      Clock clock) {
    return new UpdateSpeakerHandler(actors, store, tx, clock);
  }

  @Bean
  ListVenuesQueryHandler listVenuesQueryHandler(
      ecms.modules.planning.application.ports.dao.CatalogueDao dao) {
    return new ListVenuesQueryHandler(dao);
  }

  @Bean
  GetVenueQueryHandler getVenueQueryHandler(ecms.modules.planning.application.ports.dao.CatalogueDao dao) {
    return new GetVenueQueryHandler(dao);
  }

  @Bean
  ListRoomsQueryHandler listRoomsQueryHandler(
      ecms.modules.planning.application.ports.dao.CatalogueDao dao) {
    return new ListRoomsQueryHandler(dao);
  }

  @Bean
  GetRoomQueryHandler getRoomQueryHandler(ecms.modules.planning.application.ports.dao.CatalogueDao dao) {
    return new GetRoomQueryHandler(dao);
  }

  @Bean
  ListSpeakersQueryHandler listSpeakersQueryHandler(
      ecms.modules.planning.application.ports.dao.CatalogueDao dao) {
    return new ListSpeakersQueryHandler(dao);
  }

  @Bean
  GetSpeakerQueryHandler getSpeakerQueryHandler(
      ecms.modules.planning.application.ports.dao.CatalogueDao dao) {
    return new GetSpeakerQueryHandler(dao);
  }

  @Bean
  BrowseEventsQueryHandler browseEventsQueryHandler(
      ecms.modules.planning.application.ports.dao.ProgrammeDao dao) {
    return new BrowseEventsQueryHandler(dao);
  }

  @Bean
  OwnedEventsQueryHandler ownedEventsQueryHandler(
      ecms.modules.planning.application.ports.dao.ProgrammeDao dao) {
    return new OwnedEventsQueryHandler(dao);
  }

  @Bean
  AssignedEventsQueryHandler assignedEventsQueryHandler(
      ecms.modules.planning.application.ports.dao.ProgrammeDao dao) {
    return new AssignedEventsQueryHandler(dao);
  }

  @Bean
  PublicEventQueryHandler publicEventQueryHandler(
      ecms.modules.planning.application.ports.dao.ProgrammeDao dao) {
    return new PublicEventQueryHandler(dao);
  }

  @Bean
  PublicAgendaQueryHandler publicAgendaQueryHandler(
      ecms.modules.planning.application.ports.dao.ProgrammeDao dao) {
    return new PublicAgendaQueryHandler(dao);
  }

  @Bean
  EventWorkspaceQueryHandler eventWorkspaceQueryHandler(
      ecms.modules.planning.application.ports.dao.ProgrammeDao dao) {
    return new EventWorkspaceQueryHandler(dao);
  }

  @Bean
  OwnedSessionsQueryHandler ownedSessionsQueryHandler(
      ecms.modules.planning.application.ports.dao.ProgrammeDao dao) {
    return new OwnedSessionsQueryHandler(dao);
  }

  @Bean
  OwnedSessionQueryHandler ownedSessionQueryHandler(
      ecms.modules.planning.application.ports.dao.ProgrammeDao dao) {
    return new OwnedSessionQueryHandler(dao);
  }

  @Bean
  AssignedStaffQueryHandler assignedStaffQueryHandler(
      ecms.modules.planning.application.ports.dao.ProgrammeDao dao) {
    return new AssignedStaffQueryHandler(dao);
  }

  @Bean
  EligibleStaffQueryHandler eligibleStaffQueryHandler(
      ecms.modules.planning.application.ports.dao.ProgrammeDao dao) {
    return new EligibleStaffQueryHandler(dao);
  }

  @Bean
  DeskEventQueryHandler deskEventQueryHandler(
      ecms.modules.planning.application.ports.dao.ProgrammeDao dao) {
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
