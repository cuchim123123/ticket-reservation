package ecms.planning.adapter.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import ecms.infrastructure.web.WebInput;
import ecms.planning.application.*;
import ecms.planning.domain.*;
import ecms.shared.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class EventController {
  private final EventCommands events;
  private final SessionCommands sessions;
  private final PlanningRead read;
  private final ObjectMapper mapper;
  private static final Set<String> EVENT_FIELDS =
      Set.of(
          "title",
          "description",
          "type",
          "timezone",
          "startsAt",
          "endsAt",
          "capacity",
          "registrationOpensAt",
          "registrationClosesAt",
          "cancellationDeadline");

  public EventController(EventCommands e, SessionCommands s, PlanningRead r, ObjectMapper m) {
    events = e;
    sessions = s;
    read = r;
    mapper = m;
  }

  @GetMapping("/events")
  public Page<Map<String, Object>> browse(@RequestParam Map<String, String> q) {
    return read.events(null, "public", WebInput.options(q, "startsAt"));
  }

  @GetMapping("/organizer/events")
  public Page<Map<String, Object>> owned(Authentication a, @RequestParam Map<String, String> q) {
    return read.events(WebInput.principal(a), "owner", WebInput.options(q, "startsAt"));
  }

  @GetMapping("/operations/events")
  public Page<Map<String, Object>> assigned(Authentication a, @RequestParam Map<String, String> q) {
    return read.events(WebInput.principal(a), "desk", WebInput.options(q, "startsAt"));
  }

  @GetMapping("/events/{eid}/agenda")
  public Map<String, Object> publicAgenda(
      @PathVariable UUID eid, @RequestParam Map<String, String> filters) {
    var dto = read.detail(null, "public", eid);
    BusinessFailure.require(
        Set.of("day", "roomId", "mode").containsAll(filters.keySet()),
        "INVALID_REQUEST",
        "Unsupported agenda filter.");
    if (!filters.isEmpty()) {
      var e = (Map<String, Object>) dto.get("event");
      var zone = java.time.ZoneId.of(e.get("timezone").toString());
      var rows = (List<Map<String, Object>>) dto.get("sessions");
      dto.put(
          "sessions",
          rows.stream()
              .filter(
                  s ->
                      (!filters.containsKey("roomId")
                              || s.get("roomId").toString().equals(filters.get("roomId")))
                          && (!filters.containsKey("mode")
                              || s.get("mode").equals(filters.get("mode")))
                          && (!filters.containsKey("day")
                              || ((java.time.Instant) s.get("startsAt"))
                                  .atZone(zone)
                                  .toLocalDate()
                                  .equals(java.time.LocalDate.parse(filters.get("day")))))
              .toList());
    }
    return dto;
  }

  @GetMapping("/events/{eid}")
  public Map<String, Object> publicDetail(@PathVariable UUID eid) {
    return read.detail(null, "summary", eid);
  }

  @GetMapping("/organizer/events/{eid}")
  public Map<String, Object> workspace(Authentication a, @PathVariable UUID eid) {
    return read.detail(WebInput.principal(a), "owner", eid);
  }

  @GetMapping("/operations/events/{eid}")
  public Map<String, Object> desk(Authentication a, @PathVariable UUID eid) {
    return read.detail(WebInput.principal(a), "desk", eid);
  }

  @PostMapping("/organizer/events")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> create(Authentication a, @RequestBody EventDetails input) {
    return Map.of("id", events.save(WebInput.principal(a), null, input));
  }

  @PatchMapping("/organizer/events/{eid}")
  public Map<String, Object> edit(
      Authentication a, @PathVariable UUID eid, @RequestBody Map<String, Object> patch) {
    return Map.of(
        "id",
        events.edit(
            WebInput.principal(a),
            eid,
            old -> WebInput.merge(mapper, patch, old, EventDetails.class, EVENT_FIELDS)));
  }

  @PostMapping("/organizer/events/{eid}/{action:publish|start|complete|cancel}")
  public Map<String, Object> lifecycle(
      Authentication a, @PathVariable UUID eid, @PathVariable String action) {
    var id = events.transition(WebInput.principal(a), eid, action);
    return action.equals("cancel") ? Map.of("id", id, "status", "CANCELLED") : Map.of("id", id);
  }

  @GetMapping("/organizer/events/{eid}/sessions")
  public Page<Map<String, Object>> sessionList(
      Authentication a, @PathVariable UUID eid, @RequestParam Map<String, String> q) {
    return read.sessions(WebInput.principal(a), eid, WebInput.options(q, "startsAt"));
  }

  @GetMapping("/organizer/events/{eid}/sessions/{sid}")
  public Map<String, Object> session(
      Authentication a, @PathVariable UUID eid, @PathVariable UUID sid) {
    return read.session(WebInput.principal(a), eid, sid);
  }

  @PostMapping("/organizer/events/{eid}/sessions")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> createSession(
      Authentication a, @PathVariable UUID eid, @RequestBody SessionDetails input) {
    return Map.of("id", sessions.save(WebInput.principal(a), eid, null, input));
  }

  @PatchMapping("/organizer/events/{eid}/sessions/{sid}")
  public Map<String, Object> editSession(
      Authentication a,
      @PathVariable UUID eid,
      @PathVariable UUID sid,
      @RequestBody Map<String, Object> patch) {
    return Map.of(
        "id",
        sessions.edit(
            WebInput.principal(a),
            eid,
            sid,
            old ->
                WebInput.merge(
                    mapper,
                    patch,
                    old,
                    SessionDetails.class,
                    Set.of("title", "description", "mode", "capacity"))));
  }

  @PutMapping("/organizer/events/{eid}/sessions/{sid}/schedule")
  public Map<String, Object> schedule(
      Authentication a,
      @PathVariable UUID eid,
      @PathVariable UUID sid,
      @RequestBody Allocation input) {
    return Map.of("id", sessions.schedule(WebInput.principal(a), eid, sid, input));
  }

  public record Speakers(List<UUID> speakerIds) {}

  public record Staff(List<UUID> staffIds) {}

  @PutMapping("/organizer/events/{eid}/sessions/{sid}/speakers")
  public Map<String, Object> speakers(
      Authentication a,
      @PathVariable UUID eid,
      @PathVariable UUID sid,
      @RequestBody Speakers input) {
    return Map.of("id", sessions.speakers(WebInput.principal(a), eid, sid, input.speakerIds()));
  }

  @PostMapping("/organizer/events/{eid}/sessions/{sid}/cancel")
  public Map<String, Object> cancel(
      Authentication a, @PathVariable UUID eid, @PathVariable UUID sid) {
    return Map.of("id", sessions.cancel(WebInput.principal(a), eid, sid), "status", "CANCELLED");
  }

  @PutMapping("/organizer/events/{eid}/staff")
  public Map<String, Object> staff(
      Authentication a, @PathVariable UUID eid, @RequestBody Staff input) {
    return Map.of("id", events.staff(WebInput.principal(a), eid, input.staffIds()));
  }

  @GetMapping("/organizer/events/{eid}/staff")
  public Page<Map<String, Object>> staff(
      Authentication a, @PathVariable UUID eid, @RequestParam Map<String, String> q) {
    return read.staff(WebInput.principal(a), eid, false, WebInput.options(q, "displayName"));
  }

  @GetMapping("/organizer/events/{eid}/staff/eligible")
  public Page<Map<String, Object>> eligible(
      Authentication a, @PathVariable UUID eid, @RequestParam Map<String, String> q) {
    return read.staff(WebInput.principal(a), eid, true, WebInput.options(q, "displayName"));
  }
}
