package ecms.bootstrap;

import static ecms.infrastructure.Sql.time;

import com.fasterxml.jackson.databind.*;
import ecms.modules.identity.application.PasswordHasher;
import ecms.modules.planning.application.EventLifecycleObserver;
import ecms.modules.planning.application.model.EventCover;
import ecms.modules.planning.application.ports.repositories.EventCoverRepository;
import ecms.modules.planning.presentation.http.dto.CoverUpload;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "ecms.demo", havingValue = "true")
public class DemoData implements ApplicationRunner {
  private final JdbcTemplate jdbc;
  private final ObjectMapper mapper;
  private final PasswordHasher passwords;
  private static final Instant FIXTURE_EPOCH = Instant.parse("2026-12-01T03:10:00Z");
  private final TransactionRunner tx;
  private final Clock clock;
  private final EventCoverRepository covers;
  private final EventLifecycleObserver lifecycle;

  public DemoData(
      JdbcTemplate j,
      ObjectMapper m,
      PasswordHasher p,
      TransactionRunner t,
      Clock clock,
      EventCoverRepository covers,
      EventLifecycleObserver lifecycle) {
    jdbc = j;
    mapper = m;
    passwords = p;
    tx = t;
    this.clock = clock;
    this.covers = covers;
    this.lifecycle = lifecycle;
  }

  public void run(ApplicationArguments args) throws Exception {
    JsonNode root;
    try (var input = new ClassPathResource("demo-fixture.json").getInputStream()) {
      root = mapper.readTree(input);
    }
    Instant now = clock.instant();
    Duration shift = Duration.between(FIXTURE_EPOCH, now);
    Map<String, EventCover> assets = new HashMap<>();
    tx.required(
        () -> {
          if (jdbc.queryForObject("select count(*) from users", Integer.class) > 0) return null;
          for (var u : root.get("users"))
            jdbc.update(
                "insert into users(id,email,display_name,password_hash,role_code,active)"
                    + " values(?,?,?,?,?,?)",
                id(u, "id"),
                str(u, "email"),
                str(u, "displayName"),
                passwords.encode(str(u, "password")),
                str(u, "role"),
                true);
          for (var v : root.get("venues"))
            jdbc.update(
                "insert into venues values(?,?,?,?)",
                id(v, "id"),
                str(v, "name"),
                str(v, "address"),
                true);
          for (var r : root.get("rooms"))
            jdbc.update(
                "insert into rooms values(?,?,?,?,?)",
                id(r, "id"),
                id(r, "venueId"),
                str(r, "name"),
                r.get("capacity").asInt(),
                true);
          for (var s : root.get("speakers"))
            jdbc.update(
                "insert into speakers values(?,?,?,?,?)",
                id(s, "id"),
                str(s, "name"),
                str(s, "bio"),
                str(s, "contactEmail"),
                true);
          for (var e : root.get("events"))
            jdbc.update(
                "insert into events values(?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                id(e, "id"),
                id(e, "organizerId"),
                str(e, "title"),
                str(e, "description"),
                str(e, "type"),
                str(e, "timezone"),
                at(e, "startsAt", shift),
                at(e, "endsAt", shift),
                e.get("capacity").asInt(),
                at(e, "registrationOpensAt", shift),
                at(e, "registrationClosesAt", shift),
                at(e, "cancellationDeadline", shift),
                str(e, "status"),
                at(e, "publishedAt", shift));
          for (var s : root.get("sessions")) {
            jdbc.update(
                "insert into sessions values(?,?,?,?,?,?,?,?,?,?,?,?,?)",
                id(s, "id"),
                id(s, "eventId"),
                str(s, "title"),
                str(s, "description"),
                str(s, "mode"),
                s.get("capacity").asInt(),
                str(s, "status"),
                at(s, "publicAt", shift),
                id(s, "roomId"),
                at(s, "startsAt", shift),
                at(s, "endsAt", shift),
                at(s, "reservationOpensAt", shift),
                at(s, "reservationClosesAt", shift));
            for (var speaker : s.get("speakerIds"))
              jdbc.update(
                  "insert into session_speakers values(?,?)",
                  id(s, "id"),
                  UUID.fromString(speaker.asText()));
          }
          for (var r : root.get("registrations")) {
            jdbc.update(
                "insert into event_registrations values(?,?,?,?,?,?,?)",
                id(r, "id"),
                id(r, "eventId"),
                id(r, "attendeeId"),
                str(r, "code"),
                str(r, "status"),
                at(r, "registeredAt", shift),
                at(r, "cancelledAt", shift));
            if (!r.get("attendance").isNull())
              jdbc.update(
                  "insert into event_attendance values(?,?,?)",
                  id(r, "id"),
                  id(r.get("attendance"), "staffId"),
                  at(r.get("attendance"), "checkedInAt", shift));
          }
          for (var r : root.get("reservations"))
            jdbc.update(
                "insert into session_reservations values(?,?,?,?,?,?,?)",
                id(r, "id"),
                id(r, "eventId"),
                id(r, "registrationId"),
                id(r, "sessionId"),
                str(r, "status"),
                at(r, "reservedAt", shift),
                at(r, "cancelledAt", shift));
          for (var a : root.get("assignments"))
            jdbc.update(
                "insert into event_staff_assignments values(?,?)",
                id(a, "eventId"),
                id(a, "userId"));
          for (var item : root.path("subscriptions"))
            jdbc.update(
                "insert into event_subscriptions(user_id,event_id,subscribed_at) values(?,?,?)",
                id(item, "userId"),
                id(item, "eventId"),
                at(item, "subscribedAt", shift));
          for (var item : root.path("covers")) {
            var cover = assets.computeIfAbsent(str(item, "asset"), DemoData::loadCover);
            covers.replace(id(item, "eventId"), cover);
          }
          for (var event : root.path("events")) {
            if (!"PUBLISHED".equals(str(event, "status"))) continue;
            var start = Instant.parse(str(event, "startsAt")).plus(shift);
            lifecycle.accept(
                new EventLifecycleObserver.Change(
                    EventLifecycleObserver.Kind.SCHEDULED, id(event, "id"), start, now));
          }
          return null;
        });
  }

  private static EventCover loadCover(String asset) {
    try (var source = new ClassPathResource("demo-covers/" + asset + ".jpg").getInputStream()) {
      byte[] bytes = source.readAllBytes();
      return CoverUpload.read(new java.io.ByteArrayInputStream(bytes), bytes.length);
    } catch (java.io.IOException e) {
      throw new IllegalStateException("Unable to read demo event cover " + asset, e);
    }
  }

  private static String str(JsonNode n, String key) {
    return n.get(key) == null || n.get(key).isNull() ? null : n.get(key).asText();
  }

  private static UUID id(JsonNode n, String key) {
    var s = str(n, key);
    return s == null ? null : UUID.fromString(s);
  }

  private static Object at(JsonNode n, String key, Duration shift) {
    var s = str(n, key);
    return s == null ? null : time(Instant.parse(s).plus(shift));
  }
}
