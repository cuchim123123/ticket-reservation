package ecms.bootstrap;

import static ecms.infrastructure.Sql.time;

import com.fasterxml.jackson.databind.*;
import ecms.identity.application.PasswordHasher;
import ecms.shared.TransactionRunner;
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
  private final TransactionRunner tx;

  public DemoData(JdbcTemplate j, ObjectMapper m, PasswordHasher p, TransactionRunner t) {
    jdbc = j;
    mapper = m;
    passwords = p;
    tx = t;
  }

  public void run(ApplicationArguments args) throws Exception {
    JsonNode root = mapper.readTree(new ClassPathResource("demo-fixture.json").getInputStream());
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
                at(e, "startsAt"),
                at(e, "endsAt"),
                e.get("capacity").asInt(),
                at(e, "registrationOpensAt"),
                at(e, "registrationClosesAt"),
                at(e, "cancellationDeadline"),
                str(e, "status"),
                at(e, "publishedAt"));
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
                at(s, "publicAt"),
                id(s, "roomId"),
                at(s, "startsAt"),
                at(s, "endsAt"),
                at(s, "reservationOpensAt"),
                at(s, "reservationClosesAt"));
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
                at(r, "registeredAt"),
                at(r, "cancelledAt"));
            if (!r.get("attendance").isNull())
              jdbc.update(
                  "insert into event_attendance values(?,?,?)",
                  id(r, "id"),
                  id(r.get("attendance"), "staffId"),
                  at(r.get("attendance"), "checkedInAt"));
          }
          for (var r : root.get("reservations"))
            jdbc.update(
                "insert into session_reservations values(?,?,?,?,?,?,?)",
                id(r, "id"),
                id(r, "eventId"),
                id(r, "registrationId"),
                id(r, "sessionId"),
                str(r, "status"),
                at(r, "reservedAt"),
                at(r, "cancelledAt"));
          for (var a : root.get("assignments"))
            jdbc.update(
                "insert into event_staff_assignments values(?,?)",
                id(a, "eventId"),
                id(a, "userId"));
          for (var n : root.get("notices"))
            jdbc.update(
                "insert into notifications values(?,?,?,?,?,?,?,?,?)",
                id(n, "id"),
                id(n, "userId"),
                id(n, "eventId"),
                id(n, "sessionId"),
                "REGISTRATION_CONFIRMED",
                str(n, "title"),
                str(n, "message"),
                at(n, "createdAt"),
                at(n, "readAt"));
          return null;
        });
  }

  private static String str(JsonNode n, String key) {
    return n.get(key) == null || n.get(key).isNull() ? null : n.get(key).asText();
  }

  private static UUID id(JsonNode n, String key) {
    var s = str(n, key);
    return s == null ? null : UUID.fromString(s);
  }

  private static Object at(JsonNode n, String key) {
    var s = str(n, key);
    return s == null ? null : time(Instant.parse(s));
  }
}
