package ecms;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import ecms.bootstrap.DemoData;
import ecms.identity.application.*;
import ecms.identity.application.publicapi.IdentityAccess;
import ecms.participation.application.*;
import ecms.planning.application.*;
import ecms.planning.domain.*;
import ecms.shared.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.*;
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
  @Autowired EventCommands events;
  @Autowired SessionCommands sessions;
  @Autowired RegistrationCommands registrations;
  @Autowired ReservationCommands reservations;
  @Autowired AttendanceCommands attendance;
  @Autowired PersonalCommands personal;
  @Autowired CatalogCommands catalog;
  @Autowired ParticipationRead read;
  @Autowired AccountCommands accounts;
  @Autowired IdentityAccess identity;
  @Autowired ParticipationStore store;
  @Autowired PlanningFacts facts;
  @Autowired ecms.participation.application.ActorAccess actors;
  @Autowired TestClock clock;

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
    var r = registrations.register(p(6), id(101));
    events.staff(p(2), id(101), List.of(id(4)));
    clock.time.set(Instant.parse("2026-12-03T01:45:00Z"));
    var checked = attendance.checkIn(p(4), id(101), null, r.code());
    events.transition(p(2), id(101), "cancel");
    assertFalse(store.registration(r.id()).confirmed());
    assertEquals(checked.checkedInAt(), store.eventAttendance(r.id()).checkedInAt());
    var report = read.report(p(2), id(101));
    assertEquals(0L, report.get("confirmed"));
    assertEquals(1L, report.get("checkedIn"));
    assertNull(report.get("rate"));
    assertEquals("INVALID_CODE", code(() -> attendance.checkIn(p(4), id(101), null, r.code())));
  }

  @Test
  void capacityReductionRacesWithEventAndSessionAdmission() throws Exception {
    published();
    registrations.register(p(6), id(101));
    var eventRace =
        race(
            () -> registrations.register(p(7), id(101)),
            () ->
                events.edit(
                    p(2),
                    id(101),
                    d ->
                        new EventDetails(
                            d.title(),
                            d.description(),
                            d.type(),
                            d.timezone(),
                            d.startsAt(),
                            d.endsAt(),
                            1,
                            d.registrationOpensAt(),
                            d.registrationClosesAt(),
                            d.cancellationDeadline())));
    assertEquals(1, eventRace.stream().filter("OK"::equals).count());
    assertTrue(eventRace.contains("EVENT_FULL") || eventRace.contains("INVALID_INPUT"));
    jdbc.update("update events set capacity=2 where id=?", id(101));
    if (store.parent(id(101), id(7)) == null) registrations.register(p(7), id(101));
    reservations.reserve(p(6), id(101), id(202));
    var sessionRace =
        race(
            () -> reservations.reserve(p(7), id(101), id(202)),
            () ->
                sessions.edit(
                    p(2),
                    id(101),
                    id(202),
                    d -> new SessionDetails(d.title(), d.description(), d.mode(), 1)));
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
      var attempt = pool.submit(() -> code(() -> registrations.register(p(6), id(101))));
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
    registrations.register(p(6), id(101));
    race(
        () -> sessions.cancel(p(2), id(101), id(202)),
        () -> reservations.reserve(p(6), id(101), id(202)));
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
        "truncate"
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
    new DemoData(jdbc, mapper, cached, tx).run(null);
    clock.time.set(Instant.parse("2026-12-01T03:10:00Z"));
  }

  void published() {
    sessions.schedule(
        p(2),
        id(101),
        id(203),
        new Allocation(
            id(22),
            Instant.parse("2026-12-03T03:00:00Z"),
            Instant.parse("2026-12-03T04:00:00Z"),
            Instant.parse("2026-11-29T02:00:00Z"),
            Instant.parse("2026-12-03T03:00:00Z")));
    events.transition(p(2), id(101), "publish");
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
            () -> registrations.register(p(6), id(101)),
            () -> registrations.register(p(7), id(101)));
    assertTrue(outcomes.contains("OK"));
    assertTrue(outcomes.contains("EVENT_FULL"));
    assertEquals(1, store.registrations(id(101)));
    jdbc.update("update events set capacity=2 where id=?", id(101));
    var user = store.parent(id(101), id(6)) != null ? p(6) : p(7);
    assertEquals("ALREADY_REGISTERED", code(() -> registrations.register(user, id(101))));
  }

  @Test
  void IT02_lastReservedPlace() throws Exception {
    published();
    registrations.register(p(6), id(101));
    registrations.register(p(7), id(101));
    var outcomes =
        race(
            () -> reservations.reserve(p(6), id(101), id(203)),
            () -> reservations.reserve(p(7), id(101), id(203)));
    assertTrue(outcomes.contains("OK"));
    assertTrue(outcomes.contains("SESSION_FULL"));
    assertEquals(1, store.reservations(id(203)));
  }

  @Test
  void IT03_personalOverlapAcrossSessions() throws Exception {
    published();
    registrations.register(p(6), id(101));
    var outcomes =
        race(
            () -> reservations.reserve(p(6), id(101), id(202)),
            () -> reservations.reserve(p(6), id(101), id(203)));
    assertTrue(outcomes.contains("OK"));
    assertTrue(outcomes.contains("PERSONAL_SCHEDULE_CONFLICT"));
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
    assertEquals("ROOM_CONFLICT", code(() -> sessions.schedule(p(2), id(101), id(203), proposal)));
    published();
    assertEquals(
        "PUBLISHED",
        jdbc.queryForObject("select status from events where id=?", String.class, id(101)));
  }

  @Test
  void IT05_speakerConflictAcrossEvents() {
    published();
    sessions.speakers(p(2), id(101), id(203), List.of(id(31)));
    assertEquals(
        "SPEAKER_CONFLICT", code(() -> sessions.speakers(p(2), id(101), id(202), List.of(id(31)))));
    assertEquals(
        1,
        jdbc.queryForObject(
            "select count(*) from session_speakers where session_id=?", Integer.class, id(202)));
  }

  @Test
  void IT06_eventCancellationAgainstRegister() throws Exception {
    published();
    race(
        () -> registrations.register(p(6), id(101)),
        () -> events.transition(p(2), id(101), "cancel"));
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
        () -> registrations.cancel(p(6), id(301)),
        () -> attendance.checkIn(p(4), id(102), null, "EC-301-K7M"));
    boolean cancelled = !store.registration(id(301)).confirmed();
    assertEquals(cancelled, store.eventAttendance(id(301)) == null);
  }

  @Test
  void IT08_duplicateAttendanceIsImmutable() throws Exception {
    var outcomes =
        race(
            () -> attendance.checkIn(p(4), id(102), null, "EC-301-K7M"),
            () -> attendance.checkIn(p(4), id(102), null, "EC-301-K7M"));
    assertEquals(List.of("OK", "OK"), outcomes);
    var original = store.eventAttendance(id(301));
    clock.time.set(Instant.parse("2026-12-02T12:00:00Z"));
    var repeat = attendance.checkIn(p(4), id(102), null, "EC-301-K7M");
    assertEquals("EXISTING", repeat.outcome());
    assertEquals(original.checkedInAt(), repeat.checkedInAt());
  }

  @Test
  void IT09_rollbackAfterParentWrite() {
    published();
    var r = registrations.register(p(6), id(101));
    reservations.reserve(p(6), id(101), id(203));
    var broken =
        (ParticipationStore)
            java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class[] {ParticipationStore.class},
                (proxy, method, args) -> {
                  if (method.getName().equals("notice"))
                    throw new BusinessFailure("INVALID_STATE", "Injected write failure");
                  try {
                    return method.invoke(store, args);
                  } catch (java.lang.reflect.InvocationTargetException e) {
                    throw e.getCause();
                  }
                });
    var command = new RegistrationCommands(broken, facts, actors, tx, clock, () -> "unused");
    assertThrows(BusinessFailure.class, () -> command.cancel(p(6), r.id()));
    assertTrue(store.registration(r.id()).confirmed());
    assertEquals(1, store.reservations(id(203)));
  }

  @Test
  void IT10_runningRoomGuardAndCapacity() {
    assertEquals(
        "ACTIVE_REFERENCES",
        code(
            () ->
                catalog.room(
                    p(2),
                    new ecms.planning.domain.Catalogue.Room(id(23), id(12), "Studio C", 1, true),
                    true)));
    assertEquals(
        "INVALID_INPUT",
        code(
            () ->
                catalog.room(
                    p(2),
                    new ecms.planning.domain.Catalogue.Room(id(23), id(11), "Studio C", 16, true),
                    true)));
  }

  @Test
  void IT11_activeRoleDependencies() {
    assertEquals(
        "ACTIVE_REFERENCES",
        code(
            () ->
                accounts.save(
                    p(1),
                    id(2),
                    new AccountCommands.Input("lan@example.test", "Lan", "ATTENDEE", true, null))));
    assertEquals(
        "ACTIVE_REFERENCES",
        code(
            () ->
                accounts.save(
                    p(1),
                    id(6),
                    new AccountCommands.Input(
                        "mai@example.test", "Mai", "ATTENDEE", false, null))));
  }

  @Test
  void IT12_reconstitutedFactsSurviveNewConnection() throws Exception {
    attendance.checkIn(p(4), id(102), null, "EC-301-K7M");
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
        accounts.save(
            p(1),
            null,
            new AccountCommands.Input(
                "second@example.test", "Second", "ADMIN", true, "EcmsDemo-26!"));
    var outcomes =
        race(
            () ->
                accounts.save(
                    p(1),
                    id(1),
                    new AccountCommands.Input("admin@example.test", "An", "ATTENDEE", true, null)),
            () ->
                accounts.save(
                    new Principal(second, 0),
                    second,
                    new AccountCommands.Input(
                        "second@example.test", "Second", "ATTENDEE", true, null)));
    assertTrue(outcomes.contains("LAST_ADMIN"));
    assertEquals(
        1,
        jdbc.queryForObject(
            "select count(*) from users where role_code='ADMIN' and active", Integer.class));
  }

  @Test
  void IT14_revocationDoesNotResurrectAndUnassignmentIsImmediate() {
    accounts.save(
        p(1),
        id(5),
        new AccountCommands.Input("relief@example.test", "Relief", "STAFF", false, null));
    accounts.save(
        p(1),
        id(5),
        new AccountCommands.Input("relief@example.test", "Relief", "STAFF", true, null));
    assertEquals("UNAUTHENTICATED", code(() -> identity.current(p(5))));
    events.staff(p(2), id(102), List.of());
    assertEquals("NOT_FOUND", code(() -> attendance.checkIn(p(4), id(102), null, "EC-301-K7M")));
  }

  @Test
  void IT15_postPublicationDraftAndFrozenBooking() {
    published();
    UUID draft =
        sessions.save(p(2), id(101), null, new SessionDetails("Private later", "", "OPEN", 1));
    assertThrows(BusinessFailure.class, () -> reservations.reserve(p(6), id(101), draft));
    var r = registrations.register(p(6), id(101));
    reservations.reserve(p(6), id(101), id(202));
    var a =
        new Allocation(
            id(23),
            Instant.parse("2026-12-03T04:00:00Z"),
            Instant.parse("2026-12-03T05:00:00Z"),
            Instant.parse("2026-11-29T02:00:00Z"),
            Instant.parse("2026-12-03T03:15:00Z"));
    assertEquals("INVALID_STATE", code(() -> sessions.schedule(p(2), id(101), id(202), a)));
  }

  @Test
  void IT16_notificationAndCascadeCommitTogether() {
    published();
    var r = registrations.register(p(6), id(101));
    reservations.reserve(p(6), id(101), id(203));
    events.transition(p(2), id(101), "cancel");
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
    events.transition(p(2), id(101), "cancel");
    assertEquals(
        1,
        jdbc.queryForObject(
            "select count(*) from notifications where event_id=? and type='EVENT_CANCELLED'",
            Integer.class,
            id(101)));
  }

  @Test
  void IT17_noticeFailureRollsBackNewRegistration() {
    published();
    jdbc.execute(
        "alter table notifications add constraint injected_failure"
            + " check(type<>'REGISTRATION_CONFIRMED') not valid");
    try {
      assertThrows(Exception.class, () -> registrations.register(p(6), id(101)));
      assertEquals(0, store.registrations(id(101)));
    } finally {
      jdbc.execute("alter table notifications drop constraint injected_failure");
    }
  }

  @Test
  void IT18_exactWindowAndMissedStartCompletion() {
    events.transition(p(2), id(107), "complete");
    assertEquals(
        "COMPLETED",
        jdbc.queryForObject("select status from events where id=?", String.class, id(107)));
    published();
    clock.time.set(Instant.parse("2026-12-03T01:00:00Z"));
    assertEquals("REGISTRATION_CLOSED", code(() -> registrations.register(p(6), id(101))));
  }

  @Test
  void IT19_sameEventForeignKeysAndPrivateOwnership() {
    assertThrows(
        org.springframework.dao.DataIntegrityViolationException.class,
        () ->
            jdbc.update("insert into agenda_items values(?,?,?,now())", id(301), id(202), id(102)));
    assertEquals("NOT_FOUND", code(() -> registrations.cancel(p(7), id(301))));
    assertEquals("NOT_FOUND", code(() -> events.transition(p(3), id(101), "publish")));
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
                events.edit(
                    p(2),
                    id(101),
                    d ->
                        new EventDetails(
                            d.title(),
                            d.description(),
                            d.type(),
                            d.timezone(),
                            d.startsAt(),
                            d.startsAt().plusSeconds(600),
                            d.capacity(),
                            d.registrationOpensAt(),
                            d.registrationClosesAt(),
                            d.cancellationDeadline()))));
    assertEquals(
        old,
        jdbc.queryForObject(
                "select starts_at from events where id=?", java.sql.Timestamp.class, id(101))
            .toInstant());
  }

  @Test
  void IT21_cancelAndReregisterRetainsHistory() {
    published();
    var first = registrations.register(p(6), id(101));
    personal.bookmark(p(6), first.id(), id(201), false);
    registrations.cancel(p(6), first.id());
    var second = registrations.register(p(6), id(101));
    assertNotEquals(first.id(), second.id());
    assertNotEquals(first.code(), second.code());
    assertNull(store.byCode(id(101), first.code()));
    assertEquals(0, ((List<?>) read.personal(p(6)).get("bookmarks")).size());
  }

  @Test
  void IT22_mergedAgendaReadOwnershipAndReport() {
    personal.bookmark(p(6), id(301), id(205), false);
    var agenda = read.agenda(p(6), new ReadOptions(0, 25, "startsAt", Map.of()));
    assertEquals(1, agenda.total());
    assertEquals(true, agenda.items().getFirst().get("bookmarked"));
    assertEquals(true, agenda.items().getFirst().get("reserved"));
    personal.read(p(6), id(501));
    var at =
        jdbc.queryForObject(
            "select read_at from notifications where id=?", java.sql.Timestamp.class, id(501));
    clock.time.set(clock.instant().plusSeconds(5));
    personal.read(p(6), id(501));
    assertEquals(
        at,
        jdbc.queryForObject(
            "select read_at from notifications where id=?", java.sql.Timestamp.class, id(501)));
    assertEquals("NOT_FOUND", code(() -> personal.read(p(7), id(501))));
    assertEquals(3L, read.report(p(2), id(102)).get("confirmed"));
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
            () -> sessions.schedule(p(2), id(101), id(203), reserved),
            () -> sessions.schedule(p(3), id(103), id(207), open));
    assertTrue(outcomes.contains("OK"));
    assertTrue(outcomes.contains("ROOM_CONFLICT"));
  }

  @Test
  void concurrentSpeakerAssignmentsAcrossTwoOwners() throws Exception {
    var outcomes =
        race(
            () -> sessions.speakers(p(2), id(101), id(201), List.of(id(31))),
            () -> sessions.speakers(p(3), id(103), id(207), List.of(id(31))));
    assertTrue(outcomes.contains("OK"));
    assertTrue(outcomes.contains("SPEAKER_CONFLICT"));
  }

  @Test
  void concurrentRoomReductionAndNewAllocation() throws Exception {
    sessions.save(
        p(2), id(101), id(203), new SessionDetails("SQL Lab", "", "RESERVATION_REQUIRED", 20));
    var allocation =
        new Allocation(
            id(22),
            Instant.parse("2026-12-03T03:00:00Z"),
            Instant.parse("2026-12-03T04:00:00Z"),
            Instant.parse("2026-11-29T02:00:00Z"),
            Instant.parse("2026-12-03T03:00:00Z"));
    var outcomes =
        race(
            () -> sessions.schedule(p(2), id(101), id(203), allocation),
            () ->
                catalog.room(
                    p(3),
                    new ecms.planning.domain.Catalogue.Room(id(22), id(11), "Lab B", 16, true),
                    true));
    assertEquals(1, outcomes.stream().filter("OK"::equals).count());
    assertTrue(outcomes.contains("INVALID_INPUT") || outcomes.contains("ACTIVE_REFERENCES"));
  }

  @Test
  void cancellationVersusFirstSessionAttendance() throws Exception {
    attendance.checkIn(p(4), id(102), null, "EC-301-K7M");
    race(
        () -> reservations.cancel(p(6), id(401)),
        () -> attendance.checkIn(p(4), id(102), id(205), "EC-301-K7M"));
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
}
