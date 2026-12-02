package ecms.modules.planning.infrastructure.persistence.dao;

import static ecms.infrastructure.Sql.time;
import static ecms.shared.BusinessFailure.require;

import ecms.shared.ReadOptions;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

final class EventDiscoveryFilters {
  record Criteria(String predicate, List<Object> arguments, ReadOptions page) {}

  private EventDiscoveryFilters() {}

  static Criteria apply(String predicate, List<Object> arguments, ReadOptions read, Instant now) {
    var conditions = new ArrayList<String>();
    conditions.add(predicate);
    var args = new ArrayList<>(arguments);
    var remaining = new HashMap<>(read.filters());
    var phase = remaining.remove("phase");
    if (phase != null) {
      switch (phase) {
        case "upcoming" -> {
          conditions.add("e.starts_at > ?");
          args.add(time(now));
        }
        case "ongoing" -> {
          conditions.add("e.starts_at <= ? and e.ends_at > ?");
          args.add(time(now));
          args.add(time(now));
        }
        case "past" -> {
          conditions.add("e.ends_at <= ?");
          args.add(time(now));
        }
        default ->
            throw new ecms.shared.BusinessFailure(
                "INVALID_REQUEST", "Choose a valid event period.");
      }
    }
    var registration = remaining.remove("registration");
    if (registration != null) {
      require(
          Set.of("open", "closed").contains(registration),
          "INVALID_REQUEST",
          "Choose a valid registration filter.");
      var open =
          "(e.status='PUBLISHED' and e.registration_opens_at<=? and e.registration_closes_at>?)";
      conditions.add(registration.equals("open") ? open : "not " + open);
      args.add(time(now));
      args.add(time(now));
    }
    var venue = remaining.remove("venue");
    if (venue != null && !venue.isBlank()) {
      conditions.add(
          """
exists(select 1 from sessions s join rooms r on r.id=s.room_id join venues v on v.id=r.venue_id
where s.event_id=e.id and s.status='SCHEDULED' and v.name ilike ? escape '!')
""");
      args.add("%" + venue.strip().replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%");
    }
    var from = remaining.remove("from");
    var to = remaining.remove("to");
    require(
        from == null || to == null || !LocalDate.parse(from).isAfter(LocalDate.parse(to)),
        "INVALID_REQUEST",
        "Choose a date range whose end is on or after its start.");
    if (from != null) {
      conditions.add("(e.ends_at at time zone e.timezone) > ?::date");
      args.add(LocalDate.parse(from));
    }
    if (to != null) {
      conditions.add("(e.starts_at at time zone e.timezone) < (?::date + 1)");
      args.add(LocalDate.parse(to));
    }
    return new Criteria(
        String.join(" and ", conditions),
        args,
        new ReadOptions(read.page(), read.pageSize(), read.sort(), remaining));
  }
}
