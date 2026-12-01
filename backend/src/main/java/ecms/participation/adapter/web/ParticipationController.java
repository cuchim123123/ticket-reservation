package ecms.participation.adapter.web;

import ecms.infrastructure.web.WebInput;
import ecms.participation.application.*;
import ecms.shared.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ParticipationController {
  private final RegistrationCommands registrations;
  private final ReservationCommands reservations;
  private final AttendanceCommands attendance;
  private final PersonalCommands personal;
  private final ParticipationRead read;

  public ParticipationController(
      RegistrationCommands r,
      ReservationCommands b,
      AttendanceCommands a,
      PersonalCommands p,
      ParticipationRead q) {
    registrations = r;
    reservations = b;
    attendance = a;
    personal = p;
    read = q;
  }

  @PostMapping("/events/{eid}/registrations")
  @ResponseStatus(HttpStatus.CREATED)
  public RegistrationCommands.Created register(Authentication a, @PathVariable UUID eid) {
    return registrations.register(WebInput.principal(a), eid);
  }

  @PostMapping("/events/{eid}/sessions/{sid}/reservations")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> reserve(
      Authentication a, @PathVariable UUID eid, @PathVariable UUID sid) {
    return Map.of("id", reservations.reserve(WebInput.principal(a), eid, sid));
  }

  @PostMapping("/me/registrations/{rid}/cancel")
  public Map<String, Object> cancelRegistration(Authentication a, @PathVariable UUID rid) {
    return Map.of("id", registrations.cancel(WebInput.principal(a), rid), "status", "CANCELLED");
  }

  @PostMapping("/me/reservations/{rid}/cancel")
  public Map<String, Object> cancelReservation(Authentication a, @PathVariable UUID rid) {
    return Map.of("id", reservations.cancel(WebInput.principal(a), rid), "status", "CANCELLED");
  }

  @GetMapping("/me/participation")
  public Map<String, Object> my(Authentication a) {
    return read.personal(WebInput.principal(a));
  }

  @GetMapping("/me/registrations")
  public Page<Map<String, Object>> registrations(
      Authentication a, @RequestParam Map<String, String> q) {
    return read.registrations(WebInput.principal(a), WebInput.options(q, "-registeredAt"));
  }

  @GetMapping("/me/registrations/{rid}")
  public Map<String, Object> registration(Authentication a, @PathVariable UUID rid) {
    return read.registration(WebInput.principal(a), rid);
  }

  @GetMapping("/me/reservations")
  public Page<Map<String, Object>> reservations(
      Authentication a, @RequestParam Map<String, String> q) {
    return read.reservations(WebInput.principal(a), WebInput.options(q, "-reservedAt"));
  }

  @GetMapping("/me/agenda")
  public Page<Map<String, Object>> agenda(Authentication a, @RequestParam Map<String, String> q) {
    return read.agenda(WebInput.principal(a), WebInput.options(q, "startsAt"));
  }

  @GetMapping("/me/notifications")
  public Page<Map<String, Object>> notices(Authentication a, @RequestParam Map<String, String> q) {
    return read.notices(WebInput.principal(a), WebInput.options(q, "-createdAt"));
  }

  public record ReadNotice(boolean read) {}

  @PatchMapping("/me/notifications/{id}")
  public Map<String, Object> notice(
      Authentication a, @PathVariable UUID id, @RequestBody ReadNotice r) {
    BusinessFailure.require(r.read(), "INVALID_INPUT", "Read marking is one-way.");
    return Map.of("id", personal.read(WebInput.principal(a), id));
  }

  @PutMapping("/me/registrations/{rid}/bookmarks/{sid}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void bookmark(Authentication a, @PathVariable UUID rid, @PathVariable UUID sid) {
    personal.bookmark(WebInput.principal(a), rid, sid, false);
  }

  @DeleteMapping("/me/registrations/{rid}/bookmarks/{sid}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void unbookmark(Authentication a, @PathVariable UUID rid, @PathVariable UUID sid) {
    personal.bookmark(WebInput.principal(a), rid, sid, true);
  }

  @GetMapping("/operations/events/{eid}/participants")
  public Map<String, Object> participants(Authentication a, @PathVariable UUID eid) {
    return read.participants(WebInput.principal(a), eid);
  }

  @GetMapping("/operations/events/{eid}/registrations")
  public Page<Map<String, Object>> participantRegistrations(
      Authentication a, @PathVariable UUID eid, @RequestParam Map<String, String> q) {
    return read.participantRegistrations(
        WebInput.principal(a), eid, WebInput.options(q, "-registeredAt"));
  }

  @GetMapping("/operations/events/{eid}/sessions/{sid}/reservations")
  public Page<Map<String, Object>> participantReservations(
      Authentication a,
      @PathVariable UUID eid,
      @PathVariable UUID sid,
      @RequestParam Map<String, String> q) {
    return read.participantReservations(
        WebInput.principal(a), eid, sid, WebInput.options(q, "-reservedAt"));
  }

  @GetMapping("/organizer/events/{eid}/report")
  public Map<String, Object> report(Authentication a, @PathVariable UUID eid) {
    return read.report(WebInput.principal(a), eid);
  }

  public record Code(String code) {}

  @PostMapping("/operations/events/{eid}/check-ins")
  public Map<String, Object> eventDesk(
      Authentication a, @PathVariable UUID eid, @RequestBody Code code) {
    return result(attendance.checkIn(WebInput.principal(a), eid, null, code.code()));
  }

  @PostMapping("/operations/events/{eid}/sessions/{sid}/check-ins")
  public Map<String, Object> sessionDesk(
      Authentication a, @PathVariable UUID eid, @PathVariable UUID sid, @RequestBody Code code) {
    return result(attendance.checkIn(WebInput.principal(a), eid, sid, code.code()));
  }

  private Map<String, Object> result(AttendanceCommands.Result r) {
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("outcome", r.outcome());
    out.put("checkedInAt", r.checkedInAt());
    out.put("displayName", r.displayName());
    out.put("registrationId", r.registrationId());
    if (r.reservationId() != null) out.put("reservationId", r.reservationId());
    return out;
  }
}
