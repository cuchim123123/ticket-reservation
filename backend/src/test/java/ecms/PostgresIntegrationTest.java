package ecms;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import ecms.bootstrap.DemoData;
import ecms.modules.identity.application.PasswordHasher;
import ecms.modules.identity.application.commands.createaccount.CreateAccountCommand;
import ecms.modules.identity.application.commands.createaccount.CreateAccountHandler;
import ecms.modules.identity.application.commands.updateaccount.UpdateAccountCommand;
import ecms.modules.identity.application.commands.updateaccount.UpdateAccountHandler;
import ecms.modules.identity.application.model.AccountData;
import ecms.modules.identity.application.model.AccountDataPatch;
import ecms.modules.identity.application.publicapi.IdentityAccess;
import ecms.modules.participation.application.PlanningFacts;
import ecms.modules.participation.application.commands.cancelregistration.CancelRegistrationCommand;
import ecms.modules.participation.application.commands.cancelregistration.CancelRegistrationHandler;
import ecms.modules.participation.application.commands.cancelreservation.CancelReservationCommand;
import ecms.modules.participation.application.commands.cancelreservation.CancelReservationHandler;
import ecms.modules.participation.application.commands.checkinevent.CheckInEventCommand;
import ecms.modules.participation.application.commands.checkinevent.CheckInEventHandler;
import ecms.modules.participation.application.commands.checkinsession.CheckInSessionCommand;
import ecms.modules.participation.application.commands.checkinsession.CheckInSessionHandler;
import ecms.modules.participation.application.commands.joinsessionwaitlist.JoinSessionWaitlistCommand;
import ecms.modules.participation.application.commands.registerforevent.RegisterForEventCommand;
import ecms.modules.participation.application.commands.registerforevent.RegisterForEventHandler;
import ecms.modules.participation.application.commands.reservesession.ReserveSessionCommand;
import ecms.modules.participation.application.commands.reservesession.ReserveSessionHandler;
import ecms.modules.participation.application.ports.repositories.ParticipationStore;
import ecms.modules.participation.application.queries.eventreport.EventReportQuery;
import ecms.modules.participation.application.queries.eventreport.EventReportQueryHandler;
import ecms.modules.participation.application.queries.myparticipation.MyParticipationQuery;
import ecms.modules.participation.application.queries.myparticipation.MyParticipationQueryHandler;
import ecms.modules.planning.application.commands.assigneventstaff.AssignEventStaffCommand;
import ecms.modules.planning.application.commands.assigneventstaff.AssignEventStaffHandler;
import ecms.modules.planning.application.commands.assignsessionspeakers.AssignSessionSpeakersCommand;
import ecms.modules.planning.application.commands.assignsessionspeakers.AssignSessionSpeakersHandler;
import ecms.modules.planning.application.commands.cancelevent.CancelEventCommand;
import ecms.modules.planning.application.commands.cancelevent.CancelEventHandler;
import ecms.modules.planning.application.commands.cancelsession.CancelSessionCommand;
import ecms.modules.planning.application.commands.cancelsession.CancelSessionHandler;
import ecms.modules.planning.application.commands.completeevent.CompleteEventCommand;
import ecms.modules.planning.application.commands.completeevent.CompleteEventHandler;
import ecms.modules.planning.application.commands.createsession.CreateSessionCommand;
import ecms.modules.planning.application.commands.createsession.CreateSessionHandler;
import ecms.modules.planning.application.commands.publishevent.PublishEventCommand;
import ecms.modules.planning.application.commands.publishevent.PublishEventHandler;
import ecms.modules.planning.application.commands.schedulesession.ScheduleSessionCommand;
import ecms.modules.planning.application.commands.schedulesession.ScheduleSessionHandler;
import ecms.modules.planning.application.commands.updateevent.UpdateEventCommand;
import ecms.modules.planning.application.commands.updateevent.UpdateEventHandler;
import ecms.modules.planning.application.commands.updateroom.UpdateRoomCommand;
import ecms.modules.planning.application.commands.updateroom.UpdateRoomHandler;
import ecms.modules.planning.application.commands.updatesession.UpdateSessionCommand;
import ecms.modules.planning.application.commands.updatesession.UpdateSessionHandler;
import ecms.modules.planning.application.model.EventDetailsPatch;
import ecms.modules.planning.application.model.RoomPatch;
import ecms.modules.planning.application.model.SessionDetailsPatch;
import ecms.modules.planning.domain.valueobjects.Allocation;
import ecms.modules.planning.domain.valueobjects.SessionDetails;
import ecms.shared.BusinessFailure;
import ecms.shared.PatchField;
import ecms.shared.Principal;
import ecms.shared.ReadOptions;
import ecms.shared.TransactionRunner;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

@SpringBootTest
class PostgresIntegrationTest {
  static PostgreSQLContainer<?> container;

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry r) {
    String url = System.getenv("ECMS_TEST_DATABASE_URL");
    if (url == null) {
      container = new PostgreSQLContainer<>("postgres:17.12");
      container.start();
      url = container.getJdbcUrl();
      try (var c =
              java.sql.DriverManager.getConnection(
                  url, container.getUsername(), container.getPassword());
          var s = c.createStatement()) {
        s.execute("create role ecms_app login password 'local-ecms'");
      } catch (java.sql.SQLException e) {
        throw new IllegalStateException(e);
      }
    }
    String finalUrl = url;
    r.add("spring.datasource.url", () -> finalUrl);
    r.add("spring.datasource.username", () -> container == null ? "ecms" : container.getUsername());
    r.add(
        "spring.datasource.password",
        () -> container == null ? "local-ecms" : container.getPassword());
    r.add("spring.flyway.user", () -> container == null ? "ecms" : container.getUsername());
    r.add(
        "spring.flyway.password", () -> container == null ? "local-ecms" : container.getPassword());
    r.add("ecms.demo", () -> false);
    r.add("ecms.reminders-enabled", () -> false);
  }

  static final class TestClock extends Clock {
    final AtomicReference<Instant> time =
        new AtomicReference<>(Instant.parse("2026-12-01T03:10:00Z"));

    public Instant instant() {
      return time.get();
    }

    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    public Clock withZone(ZoneId z) {
      return this;
    }
  }

  @TestConfiguration
  static class Config {
    @Bean
    @Primary
    TestClock testClock() {
      return new TestClock();
    }
  }

  @Autowired JdbcTemplate jdbc;
  @Autowired ObjectMapper mapper;
  @Autowired TransactionRunner tx;
  @Autowired PasswordHasher hasher;
  @Autowired RegisterForEventHandler registerForEventHandler;
  @Autowired CancelRegistrationHandler cancelRegistrationHandler;
  @Autowired AssignEventStaffHandler assignEventStaffHandler;
  @Autowired AssignSessionSpeakersHandler assignSessionSpeakersHandler;
  @Autowired CancelSessionHandler cancelSessionHandler;
  @Autowired ScheduleSessionHandler scheduleSessionHandler;
  @Autowired ReserveSessionHandler reserveSessionHandler;
  @Autowired CancelReservationHandler cancelReservationHandler;
  @Autowired CancelEventHandler cancelEventHandler;
  @Autowired PublishEventHandler publishEventHandler;
  @Autowired CompleteEventHandler completeEventHandler;
  @Autowired UpdateSessionHandler updateSessionHandler;
  @Autowired UpdateEventHandler updateEventHandler;
  @Autowired UpdateRoomHandler updateRoomHandler;
  @Autowired UpdateAccountHandler updateAccountHandler;
  @Autowired CreateAccountHandler createAccountHandler;
  @Autowired CreateSessionHandler createSessionHandler;
  @Autowired CheckInEventHandler checkInEventHandler;
  @Autowired CheckInSessionHandler checkInSessionHandler;
  @Autowired EventReportQueryHandler eventReportQueryHandler;
  @Autowired MyParticipationQueryHandler myParticipationQueryHandler;
  @Autowired IdentityAccess identity;
  @Autowired ParticipationStore store;
  @Autowired PlanningFacts facts;
  @Autowired ecms.modules.participation.application.ActorAccess actors;
  @Autowired TestClock clock;
  @Autowired ecms.modules.planning.application.EventLifecycleObserver lifecycle;
  @Autowired ecms.modules.planning.application.ports.repositories.EventCoverRepository covers;
  @Autowired ecms.modules.participation.application.ports.repositories.EventNoticeRepository eventNotices;
  @Autowired ecms.modules.participation.application.queries.inbox.InboxQueryHandler inbox;

  @Autowired
  ecms.modules.participation.application.commands.marknoticesread.MarkNoticesReadHandler readNotices;

  @Autowired
  ecms.modules.participation.application.commands.markallnoticesread.MarkAllNoticesReadHandler
      readAllNotices;

  @Autowired
  ecms.modules.participation.application.commands.subscribetoevent.SubscribeToEventHandler subscribe;

  @Autowired
  ecms.modules.participation.application.commands.unsubscribefromevent.UnsubscribeFromEventHandler
      unsubscribe;

  @Autowired ecms.modules.participation.application.ports.repositories.WaitlistRepository waitlists;

  @Autowired
  ecms.modules.participation.application.commands.joineventwaitlist.JoinEventWaitlistHandler
      joinEventWaitlist;

  @Autowired
  ecms.modules.participation.application.commands.joinsessionwaitlist.JoinSessionWaitlistHandler
      joinSessionWaitlist;

  @Autowired
  ecms.modules.participation.application.commands.leaveeventwaitlist.LeaveEventWaitlistHandler
      leaveEventWaitlist;

  @Autowired
  @org.springframework.beans.factory.annotation.Qualifier("clock")
  Clock productionClock;

  static String hash;

  @Test
  void productionTimestampsMatchDatabasePrecision() {
    assertEquals(0, productionClock.instant().getNano() % 1_000_000);
  }

  @Test
  void organizerCancellationRetainsEarlyAttendance() {
    published();
    var r = registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(101)));
    assignEventStaffHandler.execute(new AssignEventStaffCommand(p(2), id(101), List.of(id(4))));
    clock.time.set(Instant.parse("2026-12-03T01:45:00Z"));
    var checked = checkInEventHandler.execute(new CheckInEventCommand(p(4), id(101), r.code()));
    cancelEventHandler.execute(new CancelEventCommand(p(2), id(101)));
    assertFalse(store.registration(r.id()).confirmed());
    assertEquals(checked.checkedInAt(), store.eventAttendance(r.id()).checkedInAt());
    var report = eventReportQueryHandler.execute(new EventReportQuery(p(2), id(101)));
    assertEquals(0, report.confirmed());
    assertEquals(1, report.checkedIn());
    assertNull(report.rate());
    assertEquals(
        "INVALID_CODE",
        code(() -> checkInEventHandler.execute(new CheckInEventCommand(p(4), id(101), r.code()))));
  }

  @Test
  void capacityReductionRacesWithEventAndSessionAdmission() throws Exception {
    published();
    registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(101)));
    var eventRace =
        race(
            () -> registerForEventHandler.execute(new RegisterForEventCommand(p(7), id(101))),
            () ->
                updateEventHandler.execute(
                    new UpdateEventCommand(
                        p(2),
                        id(101),
                        new EventDetailsPatch(
                            PatchField.keep(),
                            PatchField.keep(),
                            PatchField.keep(),
                            PatchField.keep(),
                            PatchField.keep(),
                            PatchField.keep(),
                            PatchField.set(1),
                            PatchField.keep(),
                            PatchField.keep(),
                            PatchField.keep()))));
    assertEquals(1, eventRace.stream().filter("OK"::equals).count());
    assertTrue(eventRace.contains("EVENT_FULL") || eventRace.contains("INVALID_INPUT"));
    jdbc.update("update events set capacity=2 where id=?", id(101));
    if (store.parent(id(101), id(7)) == null)
      registerForEventHandler.execute(new RegisterForEventCommand(p(7), id(101)));
    reserveSessionHandler.execute(new ReserveSessionCommand(p(6), id(101), id(202)));
    var sessionRace =
        race(
            () -> reserveSessionHandler.execute(new ReserveSessionCommand(p(7), id(101), id(202))),
            () ->
                updateSessionHandler.execute(
                    new UpdateSessionCommand(
                        p(2),
                        id(101),
                        id(202),
                        new SessionDetailsPatch(
                            PatchField.keep(),
                            PatchField.keep(),
                            PatchField.keep(),
                            PatchField.set(1)))));
    assertEquals(1, sessionRace.stream().filter("OK"::equals).count());
    assertTrue(sessionRace.contains("SESSION_FULL") || sessionRace.contains("INVALID_INPUT"));
    assertTrue(
        store.reservations(id(202))
            <= jdbc.queryForObject(
                "select capacity from sessions where id=?", Integer.class, id(202)));
  }

  @Test
  void lockWaitUsesTheClockAfterTheLock() throws Exception {
    published();
    var locked = new CountDownLatch(1);
    var release = new CountDownLatch(1);
    try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
      var blocker =
          pool.submit(
              () ->
                  tx.required(
                      () -> {
                        jdbc.queryForList(
                            "select id from events where id=? for no key update", id(101));
                        locked.countDown();
                        try {
                          release.await(5, TimeUnit.SECONDS);
                        } catch (InterruptedException e) {
                          Thread.currentThread().interrupt();
                          throw new IllegalStateException(e);
                        }
                        return null;
                      }));
      assertTrue(locked.await(3, TimeUnit.SECONDS));
      var attempt =
          pool.submit(
              () ->
                  code(
                      () ->
                          registerForEventHandler.execute(
                              new RegisterForEventCommand(p(6), id(101)))));
      try {
        boolean waiting = false;
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        while (!waiting && System.nanoTime() < deadline) {
          waiting =
              jdbc.queryForObject(
                  "select exists(select 1 from pg_stat_activity where datname=current_database()"
                      + " and pid<>pg_backend_pid() and wait_event_type='Lock' and query ilike"
                      + " '%events%')",
                  Boolean.class);
          if (!waiting) Thread.sleep(10);
        }
        assertTrue(waiting);
        clock.time.set(Instant.parse("2026-12-03T01:00:00Z"));
      } finally {
        release.countDown();
      }
      blocker.get(5, TimeUnit.SECONDS);
      assertEquals("REGISTRATION_CLOSED", attempt.get(5, TimeUnit.SECONDS));
    } finally {
      release.countDown();
    }
  }

  @Test
  void sessionCancellationRacesWithBooking() throws Exception {
    published();
    registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(101)));
    race(
        () -> cancelSessionHandler.execute(new CancelSessionCommand(p(2), id(101), id(202))),
        () -> reserveSessionHandler.execute(new ReserveSessionCommand(p(6), id(101), id(202))));
    assertEquals(0, store.reservations(id(202)));
    assertEquals(
        "CANCELLED",
        jdbc.queryForObject("select status from sessions where id=?", String.class, id(202)));
  }

  static UUID id(int n) {
    return UUID.fromString("00000000-0000-4000-8000-" + String.format("%012d", n));
  }

  static Principal p(int n) {
    return new Principal(id(n), 0);
  }

  @BeforeEach
  void seed() throws Exception {
    jdbc.execute(
        "truncate event_subscriptions,event_reminder_jobs,waitlist_entries,event_covers,"
            + " notifications,agenda_items,session_attendance,event_attendance,session_reservations,event_registrations,session_speakers,sessions,event_staff_assignments,events,speakers,rooms,venues,users");
    if (hash == null) hash = hasher.encode("EcmsDemo-26!");
    PasswordHasher cached =
        new PasswordHasher() {
          public String encode(String p) {
            return hash;
          }

          public boolean matches(String p, String h) {
            return hasher.matches(p, h);
          }
        };
    clock.time.set(Instant.parse("2026-12-01T03:10:00Z"));
    new DemoData(jdbc, mapper, cached, tx, clock, covers, lifecycle).run(null);
  }

  void published() {
    scheduleSessionHandler.execute(
        new ScheduleSessionCommand(
            p(2),
            id(101),
            id(203),
            new Allocation(
                id(22),
                Instant.parse("2026-12-03T03:00:00Z"),
                Instant.parse("2026-12-03T04:00:00Z"),
                Instant.parse("2026-11-29T02:00:00Z"),
                Instant.parse("2026-12-03T03:00:00Z"))));
    publishEventHandler.execute(new PublishEventCommand(p(2), id(101)));
  }

  String code(Runnable r) {
    try {
      r.run();
      return "OK";
    } catch (BusinessFailure e) {
      return e.code();
    }
  }

  List<String> race(Runnable a, Runnable b) throws Exception {
    var barrier = new CyclicBarrier(2);
    try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
      var one =
          pool.submit(
              () -> {
                barrier.await();
                return code(a);
              });
      var two =
          pool.submit(
              () -> {
                barrier.await();
                return code(b);
              });
      return List.of(one.get(15, TimeUnit.SECONDS), two.get(15, TimeUnit.SECONDS));
    }
  }

  @Test
  void IT01_finalEventPlaceAndDuplicate() throws Exception {
    published();
    jdbc.update("update events set capacity=1 where id=?", id(101));
    var outcomes =
        race(
            () -> registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(101))),
            () -> registerForEventHandler.execute(new RegisterForEventCommand(p(7), id(101))));
    assertTrue(outcomes.contains("OK"));
    assertTrue(outcomes.contains("EVENT_FULL"));
    assertEquals(1, store.registrations(id(101)));
    jdbc.update("update events set capacity=2 where id=?", id(101));
    var user = store.parent(id(101), id(6)) != null ? p(6) : p(7);
    assertEquals(
        "ALREADY_REGISTERED",
        code(() -> registerForEventHandler.execute(new RegisterForEventCommand(user, id(101)))));
  }

  @Test
  void IT02_lastReservedPlace() throws Exception {
    published();
    registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(101)));
    registerForEventHandler.execute(new RegisterForEventCommand(p(7), id(101)));
    var outcomes =
        race(
            () -> reserveSessionHandler.execute(new ReserveSessionCommand(p(6), id(101), id(203))),
            () -> reserveSessionHandler.execute(new ReserveSessionCommand(p(7), id(101), id(203))));
    assertTrue(outcomes.contains("OK"));
    assertTrue(outcomes.contains("SESSION_FULL"));
    assertEquals(1, store.reservations(id(203)));
  }

  @Test
  void IT03_personalOverlapAcrossSessions() throws Exception {
    published();
    registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(101)));
    var outcomes =
        race(
            () -> reserveSessionHandler.execute(new ReserveSessionCommand(p(6), id(101), id(202))),
            () -> reserveSessionHandler.execute(new ReserveSessionCommand(p(6), id(101), id(203))));
    assertTrue(outcomes.contains("OK"));
    assertTrue(outcomes.contains("PERSONAL_SCHEDULE_CONFLICT"));
  }

  private UUID publishSecondEvent(String start) {
    var session =
        createSessionHandler.execute(
            new CreateSessionCommand(
                p(3), id(103), new SessionDetails("Second workshop", "", "RESERVATION_REQUIRED", 1)));
    scheduleSessionHandler.execute(
        new ScheduleSessionCommand(
            p(3),
            id(103),
            session,
            new Allocation(
                id(21),
                Instant.parse(start),
                Instant.parse("2026-12-03T05:00:00Z"),
                Instant.parse("2026-11-29T02:00:00Z"),
                Instant.parse(start))));
    publishEventHandler.execute(new PublishEventCommand(p(3), id(103)));
    return session;
  }

  @Test
  void overlappingEventRegistrationReturnsWarningsAndKeepsBothPlaces() {
    published();
    publishSecondEvent("2026-12-03T03:00:00Z");
    var first = registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(101)));
    var second = registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(103)));
    assertTrue(first.conflicts().isEmpty());
    assertEquals(second.id(), store.parent(id(103), id(6)).id());
    assertEquals(first.id(), store.parent(id(101), id(6)).id());
    assertEquals(1, second.conflicts().size());
    var conflict = second.conflicts().getFirst();
    assertEquals(id(101), conflict.id());
    assertEquals("Community Data Forum", conflict.title());
    assertEquals(Instant.parse("2026-12-03T02:00:00Z"), conflict.startsAt());
    assertEquals(Instant.parse("2026-12-03T09:00:00Z"), conflict.endsAt());
    assertEquals("Asia/Ho_Chi_Minh", conflict.timezone());

    var cancelled = registerForEventHandler.execute(new RegisterForEventCommand(p(7), id(101)));
    cancelRegistrationHandler.execute(new CancelRegistrationCommand(p(7), cancelled.id()));
    assertTrue(
        registerForEventHandler
            .execute(new RegisterForEventCommand(p(7), id(103)))
            .conflicts()
            .isEmpty());
  }

  @Test
  void overlappingSessionAcrossEventsBlocksReservationAndWaitlist() {
    published();
    var session = publishSecondEvent("2026-12-03T03:00:00Z");
    registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(101)));
    registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(103)));
    registerForEventHandler.execute(new RegisterForEventCommand(p(7), id(103)));
    var existing =
        reserveSessionHandler.execute(new ReserveSessionCommand(p(6), id(101), id(203)));
    var conflicting = new ReserveSessionCommand(p(6), id(103), session);
    assertEquals("PERSONAL_SCHEDULE_CONFLICT", code(() -> reserveSessionHandler.execute(conflicting)));
    reserveSessionHandler.execute(new ReserveSessionCommand(p(7), id(103), session));
    var wait = new JoinSessionWaitlistCommand(p(6), id(103), session);
    assertEquals("PERSONAL_SCHEDULE_CONFLICT", code(() -> joinSessionWaitlist.execute(wait)));
    assertFalse(waitlists.contains(id(103), session, id(6)));
    cancelReservationHandler.execute(new CancelReservationCommand(p(6), existing));
    joinSessionWaitlist.execute(wait);
    assertTrue(waitlists.contains(id(103), session, id(6)));
  }

  @Test
  void concurrentReservationsForDifferentEventsShareAttendeeLock() throws Exception {
    published();
    var session = publishSecondEvent("2026-12-03T03:00:00Z");
    registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(101)));
    registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(103)));
    var outcomes =
        race(
            () -> reserveSessionHandler.execute(new ReserveSessionCommand(p(6), id(101), id(203))),
            () -> reserveSessionHandler.execute(new ReserveSessionCommand(p(6), id(103), session)));
    assertEquals(Set.of("OK", "PERSONAL_SCHEDULE_CONFLICT"), new HashSet<>(outcomes));
    assertEquals(1, store.reservations(id(203)) + store.reservations(session));
  }

  @Test
  void adjacentSessionsAcrossEventsAreAllowed() {
    published();
    var session = publishSecondEvent("2026-12-03T04:00:00Z");
    registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(101)));
    registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(103)));
    reserveSessionHandler.execute(new ReserveSessionCommand(p(6), id(101), id(203)));
    reserveSessionHandler.execute(new ReserveSessionCommand(p(6), id(103), session));
    assertEquals(2, store.reservations(id(203)) + store.reservations(session));
  }

  @ParameterizedTest
  @ValueSource(strings = {"registration", "reservation", "session"})
  void cancelledRecordsDoNotContributeToOverlap(String cancelled) {
    published();
    var session = publishSecondEvent("2026-12-03T03:00:00Z");
    var parent = registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(101)));
    registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(103)));
    var reserved = reserveSessionHandler.execute(new ReserveSessionCommand(p(6), id(101), id(203)));
    // Isolate each predicate independently of the normal cancellation cascades.
    switch (cancelled) {
      case "registration" ->
          jdbc.update(
              "update event_registrations set status='CANCELLED',cancelled_at=registered_at where id=?",
              parent.id());
      case "reservation" ->
          jdbc.update(
              "update session_reservations set status='CANCELLED',cancelled_at=reserved_at where id=?",
              reserved);
      case "session" -> jdbc.update("update sessions set status='CANCELLED' where id=?", id(203));
      default -> throw new AssertionError(cancelled);
    }
    reserveSessionHandler.execute(new ReserveSessionCommand(p(6), id(103), session));
    assertEquals(1, store.reservations(session));
  }

  @Test
  void IT04_crossEventDraftRoomAndAdjacency() {
    var proposal =
        new Allocation(
            id(22),
            Instant.parse("2026-12-03T02:45:00Z"),
            Instant.parse("2026-12-03T04:00:00Z"),
            Instant.parse("2026-11-29T02:00:00Z"),
            Instant.parse("2026-12-03T02:45:00Z"));
    assertEquals(
        "ROOM_CONFLICT",
        code(
            () ->
                scheduleSessionHandler.execute(
                    new ScheduleSessionCommand(p(2), id(101), id(203), proposal))));
    published();
    assertEquals(
        "PUBLISHED",
        jdbc.queryForObject("select status from events where id=?", String.class, id(101)));
  }

  @Test
  void IT05_speakerConflictAcrossEvents() {
    published();
    assignSessionSpeakersHandler.execute(
        new AssignSessionSpeakersCommand(p(2), id(101), id(203), List.of(id(31))));
    assertEquals(
        "SPEAKER_CONFLICT",
        code(
            () ->
                assignSessionSpeakersHandler.execute(
                    new AssignSessionSpeakersCommand(p(2), id(101), id(202), List.of(id(31))))));
    assertEquals(
        1,
        jdbc.queryForObject(
            "select count(*) from session_speakers where session_id=?", Integer.class, id(202)));
  }

  @Test
  void IT06_eventCancellationAgainstRegister() throws Exception {
    published();
    race(
        () -> registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(101))),
        () -> cancelEventHandler.execute(new CancelEventCommand(p(2), id(101))));
    assertEquals(0, store.registrations(id(101)));
    assertEquals(
        0,
        jdbc.queryForObject(
            "select count(*) from sessions where event_id=? and status<>'CANCELLED'",
            Integer.class,
            id(101)));
  }

  @Test
  void IT07_cancellationAgainstEventCheckIn() throws Exception {
    jdbc.update("update events set cancellation_deadline=starts_at where id=?", id(102));
    clock.time.set(Instant.parse("2026-12-01T01:45:00Z"));
    race(
        () -> cancelRegistrationHandler.execute(new CancelRegistrationCommand(p(6), id(301))),
        () -> checkInEventHandler.execute(new CheckInEventCommand(p(4), id(102), "EC-301-K7M")));
    boolean cancelled = !store.registration(id(301)).confirmed();
    assertEquals(cancelled, store.eventAttendance(id(301)) == null);
  }

  @Test
  void IT08_duplicateAttendanceIsImmutable() throws Exception {
    var outcomes =
        race(
            () -> checkInEventHandler.execute(new CheckInEventCommand(p(4), id(102), "EC-301-K7M")),
            () ->
                checkInEventHandler.execute(new CheckInEventCommand(p(4), id(102), "EC-301-K7M")));
    assertEquals(List.of("OK", "OK"), outcomes);
    var original = store.eventAttendance(id(301));
    clock.time.set(Instant.parse("2026-12-02T12:00:00Z"));
    var repeat = checkInEventHandler.execute(new CheckInEventCommand(p(4), id(102), "EC-301-K7M"));
    assertEquals("EXISTING", repeat.outcome());
    assertEquals(original.checkedInAt(), repeat.checkedInAt());
  }

  @Test
  void IT09_rollbackAfterParentWrite() {
    published();
    var r = registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(101)));
    reserveSessionHandler.execute(new ReserveSessionCommand(p(6), id(101), id(203)));
    var broken =
        (ParticipationStore)
            java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class[] {ParticipationStore.class},
                (proxy, method, args) -> {
                  if (method.getName().equals("cancelChildren"))
                    throw new BusinessFailure("INVALID_STATE", "Injected write failure");
                  try {
                    return method.invoke(store, args);
                  } catch (java.lang.reflect.InvocationTargetException e) {
                    throw e.getCause();
                  }
                });
    var command = new CancelRegistrationHandler(broken, broken, broken, facts, actors, tx, clock);
    assertThrows(
        BusinessFailure.class, () -> command.execute(new CancelRegistrationCommand(p(6), r.id())));
    assertTrue(store.registration(r.id()).confirmed());
    assertEquals(1, store.reservations(id(203)));
  }

  @Test
  void IT10_runningRoomGuardAndCapacity() {
    assertEquals(
        "ACTIVE_REFERENCES",
        code(
            () ->
                updateRoomHandler.execute(
                    new UpdateRoomCommand(
                        p(2),
                        id(23),
                        new RoomPatch(
                            PatchField.set(id(12)),
                            PatchField.set("Studio C"),
                            PatchField.set(1),
                            PatchField.set(true))))));
    assertEquals(
        "INVALID_INPUT",
        code(
            () ->
                updateRoomHandler.execute(
                    new UpdateRoomCommand(
                        p(2),
                        id(23),
                        new RoomPatch(
                            PatchField.set(id(11)),
                            PatchField.set("Studio C"),
                            PatchField.set(16),
                            PatchField.set(true))))));
  }

  @Test
  void IT11_activeRoleDependencies() {
    assertEquals(
        "ACTIVE_REFERENCES",
        code(
            () ->
                updateAccountHandler.execute(
                    new UpdateAccountCommand(
                        p(1),
                        id(2),
                        new AccountDataPatch(
                            PatchField.set("lan@example.test"),
                            PatchField.set("Lan"),
                            PatchField.set("ATTENDEE"),
                            PatchField.set(true))))));
    assertEquals(
        "ACTIVE_REFERENCES",
        code(
            () ->
                updateAccountHandler.execute(
                    new UpdateAccountCommand(
                        p(1),
                        id(6),
                        new AccountDataPatch(
                            PatchField.set("mai@example.test"),
                            PatchField.set("Mai"),
                            PatchField.set("ATTENDEE"),
                            PatchField.set(false))))));
  }

  @Test
  void IT12_reconstitutedFactsSurviveNewConnection() throws Exception {
    checkInEventHandler.execute(new CheckInEventCommand(p(4), id(102), "EC-301-K7M"));
    try (var connection = jdbc.getDataSource().getConnection();
        var stmt =
            connection.prepareStatement(
                "select count(*) from event_attendance where registration_id=?")) {
      stmt.setObject(1, id(301));
      try (var rows = stmt.executeQuery()) {
        rows.next();
        assertEquals(1, rows.getInt(1));
      }
    }
  }

  @Test
  void IT13_concurrentLastAdministrator() throws Exception {
    UUID second =
        createAccountHandler.execute(
            new CreateAccountCommand(
                p(1),
                new AccountData("second@example.test", "Second", "ADMIN", true, "EcmsDemo-26!")));
    var outcomes =
        race(
            () ->
                updateAccountHandler.execute(
                    new UpdateAccountCommand(
                        p(1),
                        id(1),
                        new AccountDataPatch(
                            PatchField.set("admin@example.test"),
                            PatchField.set("An"),
                            PatchField.set("ATTENDEE"),
                            PatchField.set(true)))),
            () ->
                updateAccountHandler.execute(
                    new UpdateAccountCommand(
                        new Principal(second, 0),
                        second,
                        new AccountDataPatch(
                            PatchField.set("second@example.test"),
                            PatchField.set("Second"),
                            PatchField.set("ATTENDEE"),
                            PatchField.set(true)))));
    assertTrue(outcomes.contains("LAST_ADMIN"));
    assertEquals(
        1,
        jdbc.queryForObject(
            "select count(*) from users where role_code='ADMIN' and active", Integer.class));
  }

  @Test
  void IT14_revocationDoesNotResurrectAndUnassignmentIsImmediate() {
    updateAccountHandler.execute(
        new UpdateAccountCommand(
            p(1),
            id(5),
            new AccountDataPatch(
                PatchField.set("relief@example.test"),
                PatchField.set("Relief"),
                PatchField.set("STAFF"),
                PatchField.set(false))));
    updateAccountHandler.execute(
        new UpdateAccountCommand(
            p(1),
            id(5),
            new AccountDataPatch(
                PatchField.set("relief@example.test"),
                PatchField.set("Relief"),
                PatchField.set("STAFF"),
                PatchField.set(true))));
    assertEquals("UNAUTHENTICATED", code(() -> identity.current(p(5))));
    assignEventStaffHandler.execute(new AssignEventStaffCommand(p(2), id(102), List.of()));
    assertEquals(
        "NOT_FOUND",
        code(
            () ->
                checkInEventHandler.execute(new CheckInEventCommand(p(4), id(102), "EC-301-K7M"))));
  }

  @Test
  void IT15_postPublicationDraftAndFrozenBooking() {
    published();
    UUID draft =
        createSessionHandler.execute(
            new CreateSessionCommand(
                p(2), id(101), new SessionDetails("Private later", "", "OPEN", 1)));
    assertThrows(
        BusinessFailure.class,
        () -> reserveSessionHandler.execute(new ReserveSessionCommand(p(6), id(101), draft)));
    var r = registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(101)));
    reserveSessionHandler.execute(new ReserveSessionCommand(p(6), id(101), id(202)));
    var a =
        new Allocation(
            id(23),
            Instant.parse("2026-12-03T04:00:00Z"),
            Instant.parse("2026-12-03T05:00:00Z"),
            Instant.parse("2026-11-29T02:00:00Z"),
            Instant.parse("2026-12-03T03:15:00Z"));
    assertEquals(
        "INVALID_STATE",
        code(
            () ->
                scheduleSessionHandler.execute(
                    new ScheduleSessionCommand(p(2), id(101), id(202), a))));
  }

  @Test
  void IT16_notificationAndCascadeCommitTogether() {
    published();
    var r = registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(101)));
    reserveSessionHandler.execute(new ReserveSessionCommand(p(6), id(101), id(203)));
    subscribe.execute(
        new ecms.modules.participation.application.commands.subscribetoevent.SubscribeToEventCommand(
            p(6), id(101)));
    subscribe.execute(
        new ecms.modules.participation.application.commands.subscribetoevent.SubscribeToEventCommand(
            p(7), id(101)));
    cancelEventHandler.execute(new CancelEventCommand(p(2), id(101)));
    assertFalse(store.registration(r.id()).confirmed());
    assertEquals(0, store.reservations(id(203)));
    assertEquals(
        1,
        jdbc.queryForObject(
            "select count(*) from notifications where user_id=? and event_id=? and"
                + " type='EVENT_CANCELLED'",
            Integer.class,
            id(6),
            id(101)));
    cancelEventHandler.execute(new CancelEventCommand(p(2), id(101)));
    assertEquals(
        2,
        jdbc.queryForObject(
            "select count(*) from notifications where event_id=? and type='EVENT_CANCELLED'",
            Integer.class,
            id(101)));
  }

  @Test
  void eventSubscriptionsAreIndependentAndIdempotent() {
    published();
    var subscribeCommand =
        new ecms.modules.participation.application.commands.subscribetoevent.SubscribeToEventCommand(
            p(6), id(101));
    subscribe.execute(subscribeCommand);
    subscribe.execute(subscribeCommand);
    assertEquals(
        1,
        jdbc.queryForObject(
            "select count(*) from event_subscriptions where user_id=? and event_id=?",
            Integer.class,
            id(6),
            id(101)));
    assertEquals(0, store.registrations(id(101)));
    var r = registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(101)));
    assertEquals(
        0,
        jdbc.queryForObject(
            "select count(*) from notifications where event_id=?", Integer.class, id(101)));
    var remove =
        new ecms.modules.participation.application.commands.unsubscribefromevent
            .UnsubscribeFromEventCommand(p(6), id(101));
    unsubscribe.execute(remove);
    unsubscribe.execute(remove);
    assertTrue(store.registration(r.id()).confirmed());
    subscribe.execute(subscribeCommand);
    cancelRegistrationHandler.execute(new CancelRegistrationCommand(p(6), r.id()));
    assertEquals(
        1,
        jdbc.queryForObject(
            "select count(*) from event_subscriptions where event_id=?", Integer.class, id(101)));
  }

  @Test
  void remindersUseOriginalMilestoneAndRetryAtomically() {
    jdbc.update("delete from event_reminder_jobs where event_id<>?", id(800));
    Instant due =
        jdbc.queryForObject(
                "select due_at from event_reminder_jobs where event_id=? and"
                    + " type='EVENT_REMINDER_3D'",
                java.sql.Timestamp.class,
                id(800))
            .toInstant();
    for (int i = 0; i < 3; i++)
      jdbc.update(
          "insert into event_subscriptions values(?,?,?)",
          id(604 + i),
          id(800),
          java.sql.Timestamp.from(due.plusSeconds(i - 1)));
    clock.time.set(due.plusSeconds(60));
    jdbc.execute(
        "alter table notifications add constraint injected_reminder_failure check(type <>"
            + " 'EVENT_REMINDER_3D') not valid");
    try {
      assertThrows(
          org.springframework.dao.DataIntegrityViolationException.class,
          () -> tx.required(() -> eventNotices.processReminder(clock.instant())));
      assertEquals(
          0,
          jdbc.queryForObject(
              "select count(*) from event_reminder_jobs where completed_at is not null",
              Integer.class));
    } finally {
      jdbc.execute("alter table notifications drop constraint injected_reminder_failure");
    }
    assertTrue(tx.required(() -> eventNotices.processReminder(clock.instant())));
    assertFalse(tx.required(() -> eventNotices.processReminder(clock.instant())));
    assertEquals(
        List.of(id(604)),
        jdbc.queryForList(
            "select user_id from notifications where user_id in (?,?,?) and"
                + " type='EVENT_REMINDER_3D'",
            UUID.class,
            id(604),
            id(605),
            id(606)));
    assertEquals(
        1,
        jdbc.queryForObject(
            "select count(*) from notifications where user_id=? and type='EVENT_REMINDER_3D'",
            Integer.class,
            id(7)));
    jdbc.update("update events set starts_at=starts_at+interval '1 hour' where id=?", id(800));
    clock.time.set(due.plusSeconds(2 * 86400));
    assertTrue(tx.required(() -> eventNotices.processReminder(clock.instant())));
    assertEquals(
        0,
        jdbc.queryForObject(
            "select count(*) from notifications where type='EVENT_REMINDER_1D'", Integer.class));
  }

  @Test
  void IT18_exactWindowAndMissedStartCompletion() {
    completeEventHandler.execute(new CompleteEventCommand(p(2), id(107)));
    assertEquals(
        "COMPLETED",
        jdbc.queryForObject("select status from events where id=?", String.class, id(107)));
    published();
    clock.time.set(Instant.parse("2026-12-03T01:00:00Z"));
    assertEquals(
        "REGISTRATION_CLOSED",
        code(() -> registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(101)))));
  }

  @Test
  void IT19_sameEventForeignKeysAndPrivateOwnership() {
    assertThrows(
        org.springframework.dao.DataIntegrityViolationException.class,
        () ->
            jdbc.update("insert into agenda_items values(?,?,?,now())", id(301), id(202), id(102)));
    assertEquals(
        "NOT_FOUND",
        code(
            () -> cancelRegistrationHandler.execute(new CancelRegistrationCommand(p(7), id(301)))));
    assertEquals(
        "NOT_FOUND",
        code(() -> publishEventHandler.execute(new PublishEventCommand(p(3), id(101)))));
  }

  @Test
  void IT20_rangeEditAndInactiveResource() {
    var old =
        jdbc.queryForObject(
                "select starts_at from events where id=?", java.sql.Timestamp.class, id(101))
            .toInstant();
    assertEquals(
        "INVALID_INPUT",
        code(
            () ->
                updateEventHandler.execute(
                    new UpdateEventCommand(
                        p(2),
                        id(101),
                        new EventDetailsPatch(
                            PatchField.keep(),
                            PatchField.keep(),
                            PatchField.keep(),
                            PatchField.keep(),
                            PatchField.keep(),
                            PatchField.set(
                                ((java.sql.Timestamp)
                                        jdbc.queryForObject(
                                            "select starts_at from events where id=?",
                                            java.sql.Timestamp.class,
                                            id(101)))
                                    .toInstant()
                                    .plusSeconds(600)),
                            PatchField.keep(),
                            PatchField.keep(),
                            PatchField.keep(),
                            PatchField.keep())))));
    assertEquals(
        old,
        jdbc.queryForObject(
                "select starts_at from events where id=?", java.sql.Timestamp.class, id(101))
            .toInstant());
  }

  @Test
  void IT21_cancelAndReregisterRetainsHistory() {
    published();
    var first = registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(101)));
    jdbc.update(
        "insert into agenda_items values(?,?,?,?)",
        first.id(),
        id(201),
        id(101),
        java.sql.Timestamp.from(clock.instant()));
    cancelRegistrationHandler.execute(new CancelRegistrationCommand(p(6), first.id()));
    var second = registerForEventHandler.execute(new RegisterForEventCommand(p(6), id(101)));
    assertNotEquals(first.id(), second.id());
    assertNotEquals(first.code(), second.code());
    assertNull(store.byCode(id(101), first.code()));
    assertEquals(
        0,
        ((List<?>) myParticipationQueryHandler.execute(new MyParticipationQuery(p(6))).bookmarks())
            .size());
  }

  @Test
  void inboxCursorAndReadOperationsStayWithinTheOwner() {
    for (int i = 501; i <= 504; i++) {
      jdbc.update(
          "insert into notifications(id,user_id,event_id,type,title,message,created_at,dedupe_key)"
              + " values(?,?,?,'EVENT_CANCELLED','Cancelled','Event cancelled',?,?)",
          id(i),
          i == 504 ? id(7) : id(6),
          id(102),
          java.sql.Timestamp.from(clock.instant()),
          "test-" + i);
    }
    var one =
        inbox.execute(
            new ecms.modules.participation.application.queries.inbox.InboxQuery(p(6), false, 1, null));
    assertEquals(3, one.unreadCount());
    assertEquals(id(503), one.items().getFirst().id());
    var two =
        inbox.execute(
            new ecms.modules.participation.application.queries.inbox.InboxQuery(
                p(6), false, 2, one.nextCursor()));
    assertEquals(List.of(id(502), id(501)), two.items().stream().map(i -> i.id()).toList());
    readNotices.execute(
        new ecms.modules.participation.application.commands.marknoticesread.MarkNoticesReadCommand(
            p(6), List.of(id(503), id(504))));
    assertEquals(
        2,
        inbox
            .execute(
                new ecms.modules.participation.application.queries.inbox.InboxQuery(p(6), true, 20, null))
            .unreadCount());
    readAllNotices.execute(
        new ecms.modules.participation.application.commands.markallnoticesread.MarkAllNoticesReadCommand(
            p(6)));
    assertEquals(
        0,
        inbox
            .execute(
                new ecms.modules.participation.application.queries.inbox.InboxQuery(p(6), true, 20, null))
            .unreadCount());
    assertEquals(
        1,
        inbox
            .execute(
                new ecms.modules.participation.application.queries.inbox.InboxQuery(p(7), true, 20, null))
            .unreadCount());
    assertEquals(
        3, eventReportQueryHandler.execute(new EventReportQuery(p(2), id(102))).confirmed());
  }

  @Test
  void concurrentRoomSchedulingAcrossTwoOwners() throws Exception {
    var reserved =
        new Allocation(
            id(21),
            Instant.parse("2026-12-03T03:00:00Z"),
            Instant.parse("2026-12-03T04:00:00Z"),
            Instant.parse("2026-11-29T02:00:00Z"),
            Instant.parse("2026-12-03T03:00:00Z"));
    var open = new Allocation(id(21), reserved.startsAt(), reserved.endsAt(), null, null);
    var outcomes =
        race(
            () ->
                scheduleSessionHandler.execute(
                    new ScheduleSessionCommand(p(2), id(101), id(203), reserved)),
            () ->
                scheduleSessionHandler.execute(
                    new ScheduleSessionCommand(p(3), id(103), id(207), open)));
    assertTrue(outcomes.contains("OK"));
    assertTrue(outcomes.contains("ROOM_CONFLICT"));
  }

  @Test
  void concurrentSpeakerAssignmentsAcrossTwoOwners() throws Exception {
    var outcomes =
        race(
            () ->
                assignSessionSpeakersHandler.execute(
                    new AssignSessionSpeakersCommand(p(2), id(101), id(201), List.of(id(31)))),
            () ->
                assignSessionSpeakersHandler.execute(
                    new AssignSessionSpeakersCommand(p(3), id(103), id(207), List.of(id(31)))));
    assertTrue(outcomes.contains("OK"));
    assertTrue(outcomes.contains("SPEAKER_CONFLICT"));
  }

  @Test
  void concurrentRoomReductionAndNewAllocation() throws Exception {
    updateSessionHandler.execute(
        new UpdateSessionCommand(
            p(2),
            id(101),
            id(203),
            new SessionDetailsPatch(
                PatchField.set("SQL Lab"),
                PatchField.set(""),
                PatchField.set("RESERVATION_REQUIRED"),
                PatchField.set(20))));
    var allocation =
        new Allocation(
            id(22),
            Instant.parse("2026-12-03T03:00:00Z"),
            Instant.parse("2026-12-03T04:00:00Z"),
            Instant.parse("2026-11-29T02:00:00Z"),
            Instant.parse("2026-12-03T03:00:00Z"));
    var outcomes =
        race(
            () ->
                scheduleSessionHandler.execute(
                    new ScheduleSessionCommand(p(2), id(101), id(203), allocation)),
            () ->
                updateRoomHandler.execute(
                    new UpdateRoomCommand(
                        p(3),
                        id(22),
                        new RoomPatch(
                            PatchField.set(id(11)),
                            PatchField.set("Lab B"),
                            PatchField.set(16),
                            PatchField.set(true)))));
    assertEquals(1, outcomes.stream().filter("OK"::equals).count());
    assertTrue(outcomes.contains("INVALID_INPUT") || outcomes.contains("ACTIVE_REFERENCES"));
  }

  @Test
  void cancellationVersusFirstSessionAttendance() throws Exception {
    checkInEventHandler.execute(new CheckInEventCommand(p(4), id(102), "EC-301-K7M"));
    race(
        () -> cancelReservationHandler.execute(new CancelReservationCommand(p(6), id(401))),
        () ->
            checkInSessionHandler.execute(
                new CheckInSessionCommand(p(4), id(102), id(205), "EC-301-K7M")));
    assertEquals(!store.reservation(id(401)).confirmed(), store.sessionAttendance(id(401)) == null);
  }

  @Test
  void databaseRejectsAttendanceMutationFromRuntimeRole() throws Exception {
    String url =
        container == null ? System.getenv("ECMS_TEST_DATABASE_URL") : container.getJdbcUrl();
    try (var connection = java.sql.DriverManager.getConnection(url, "ecms_app", "local-ecms");
        var statement = connection.createStatement()) {
      assertThrows(
          java.sql.SQLException.class,
          () -> statement.executeUpdate("update event_attendance set checked_in_at=now()"));
      assertThrows(
          java.sql.SQLException.class,
          () -> statement.executeUpdate("delete from session_attendance"));
    }
  }

  @Test
  void readRoundTripsStayBoundedAcrossMultipleEventsAndSessions() {
    var calls = new java.util.concurrent.atomic.AtomicInteger();
    var source =
        new org.springframework.jdbc.datasource.DelegatingDataSource(jdbc.getDataSource()) {
          @Override
          public java.sql.Connection getConnection() throws java.sql.SQLException {
            var connection = super.getConnection();
            return (java.sql.Connection)
                java.lang.reflect.Proxy.newProxyInstance(
                    getClass().getClassLoader(),
                    new Class[] {java.sql.Connection.class},
                    (proxy, method, args) -> {
                      if (method.getName().equals("prepareStatement")
                          || method.getName().equals("createStatement")) calls.incrementAndGet();
                      try {
                        return method.invoke(connection, args);
                      } catch (java.lang.reflect.InvocationTargetException ex) {
                        throw ex.getCause();
                      }
                    });
          }
        };
    var projection = new ecms.infrastructure.ProjectionSql(new JdbcTemplate(source), tx);
    var mappings = new ecms.infrastructure.ProjectionMapper(mapper);
    var events =
        new ecms.modules.planning.infrastructure.persistence.dao.JdbcPlanningRead(
            mappings, projection, tx, clock);
    var participation =
        new ecms.modules.participation.infrastructure.persistence.dao.JdbcParticipationRead(
            mappings,
            projection,
            tx,
            clock,
            new ecms.modules.participation.infrastructure.persistence.dao.JdbcWaitlistDao(projection));
    var options = new ReadOptions(0, 100, "startsAt", Map.of());
    assertTrue(events.browseEvents(null, options).items().size() > 1);
    assertEquals(2, calls.getAndSet(0));
    assertTrue(events.eventWorkspace(p(2), id(101)).sessions().size() > 1);
    assertTrue(calls.getAndSet(0) <= 10);
    assertTrue(participation.eventReport(p(2), id(101)).sessions().size() > 1);
    assertTrue(calls.getAndSet(0) <= 5);
    participation.myParticipation(p(6));
    assertTrue(calls.get() <= 11);
  }

  @Test
  void fullWaitlistsNeverClaimCapacityAndDisappearWhenPlacesAreBooked() {
    published();
    var eventId = id(101);
    var sessionId = id(203);
    assertEquals(
        "PLACE_AVAILABLE",
        code(
            () ->
                joinEventWaitlist.execute(
                    new ecms.modules.participation.application.commands.joineventwaitlist
                        .JoinEventWaitlistCommand(p(8), eventId))));
    registerForEventHandler.execute(new RegisterForEventCommand(p(6), eventId));
    registerForEventHandler.execute(new RegisterForEventCommand(p(7), eventId));
    var eventInterest =
        new ecms.modules.participation.application.commands.joineventwaitlist.JoinEventWaitlistCommand(
            p(8), eventId);
    joinEventWaitlist.execute(eventInterest);
    joinEventWaitlist.execute(eventInterest);
    assertEquals(
        1, myParticipationQueryHandler.execute(new MyParticipationQuery(p(8))).waitlist().size());
    assertEquals(2, store.registrations(eventId));
    reserveSessionHandler.execute(new ReserveSessionCommand(p(6), eventId, sessionId));
    var sessionInterest =
        new ecms.modules.participation.application.commands.joinsessionwaitlist.JoinSessionWaitlistCommand(
            p(7), eventId, sessionId);
    joinSessionWaitlist.execute(sessionInterest);
    assertEquals(1, store.reservations(sessionId));
    var release = store.booking(store.parent(eventId, p(6).id()).id(), sessionId);
    cancelReservationHandler.execute(new CancelReservationCommand(p(6), release.id()));
    assertTrue(waitlists.contains(eventId, sessionId, p(7).id()));
    assertEquals(0, store.reservations(sessionId));
    reserveSessionHandler.execute(new ReserveSessionCommand(p(7), eventId, sessionId));
    assertFalse(waitlists.contains(eventId, sessionId, p(7).id()));
    leaveEventWaitlist.execute(
        new ecms.modules.participation.application.commands.leaveeventwaitlist.LeaveEventWaitlistCommand(
            p(8), eventId));
    assertFalse(waitlists.contains(eventId, null, p(8).id()));
  }

  @Test
  void registrationRetriesARealUniqueConflictAndShortCodesCheckInAtBothDesks() {
    published();
    var eventId = id(101);
    var sessionId = id(202);
    // Force a collision with a seeded legacy code and then allocate a new short pass.
    var values = new java.util.ArrayDeque<>(List.of("EC-301-K7M", "ABCDE-FGHJK"));
    var handler =
        new RegisterForEventHandler(store, facts, actors, tx, clock, values::remove, waitlists);
    var pass = handler.execute(new RegisterForEventCommand(p(6), eventId));
    assertEquals("ABCDE-FGHJK", pass.code());
    assertTrue(values.isEmpty());
    reserveSessionHandler.execute(new ReserveSessionCommand(p(6), eventId, sessionId));
    assignEventStaffHandler.execute(new AssignEventStaffCommand(p(2), eventId, List.of(id(4))));
    clock.time.set(facts.session(eventId, sessionId).start());
    assertEquals(
        "RECORDED",
        checkInEventHandler
            .execute(new CheckInEventCommand(p(4), eventId, "abcdefghjk"))
            .outcome());
    assertEquals(
        "RECORDED",
        checkInSessionHandler
            .execute(new CheckInSessionCommand(p(4), eventId, sessionId, "ABCDE FGHJK"))
            .outcome());
  }
}
