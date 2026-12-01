package ecms.planning.adapter.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import ecms.infrastructure.web.WebInput;
import ecms.planning.application.*;
import ecms.planning.domain.Catalogue.*;
import ecms.shared.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {
  private final CatalogCommands commands;
  private final PlanningRead read;
  private final ObjectMapper mapper;

  public CatalogController(CatalogCommands c, PlanningRead r, ObjectMapper m) {
    commands = c;
    read = r;
    mapper = m;
  }

  @GetMapping("/{kind:venues|rooms|speakers}")
  public Page<Map<String, Object>> list(
      Authentication a, @PathVariable String kind, @RequestParam Map<String, String> q) {
    return read.catalogue(WebInput.principal(a), kind, WebInput.options(q, "name"));
  }

  @GetMapping("/{kind:venues|rooms|speakers}/{id}")
  public Map<String, Object> item(
      Authentication a, @PathVariable String kind, @PathVariable UUID id) {
    return read.catalogueItem(WebInput.principal(a), kind, id);
  }

  public record VenueInput(String name, String address, boolean active) {}

  public record RoomInput(String name, UUID venueId, int capacity, boolean active) {}

  public record SpeakerInput(String name, String bio, String contactEmail, boolean active) {}

  @PostMapping("/venues")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> venue(Authentication a, @RequestBody VenueInput v) {
    return Map.of(
        "id",
        commands.venue(
            WebInput.principal(a),
            new Venue(UUID.randomUUID(), v.name(), v.address(), v.active()),
            false));
  }

  @PostMapping("/rooms")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> room(Authentication a, @RequestBody RoomInput r) {
    return Map.of(
        "id",
        commands.room(
            WebInput.principal(a),
            new Room(UUID.randomUUID(), r.venueId(), r.name(), r.capacity(), r.active()),
            false));
  }

  @PostMapping("/speakers")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> speaker(Authentication a, @RequestBody SpeakerInput s) {
    return Map.of(
        "id",
        commands.speaker(
            WebInput.principal(a),
            new Speaker(UUID.randomUUID(), s.name(), s.bio(), s.contactEmail(), s.active()),
            false));
  }

  @PatchMapping("/venues/{id}")
  public Map<String, Object> venue(
      Authentication a, @PathVariable UUID id, @RequestBody Map<String, Object> patch) {
    return Map.of(
        "id",
        commands.editVenue(
            WebInput.principal(a),
            id,
            old ->
                WebInput.merge(
                    mapper, patch, old, Venue.class, Set.of("name", "address", "active"))));
  }

  @PatchMapping("/rooms/{id}")
  public Map<String, Object> room(
      Authentication a, @PathVariable UUID id, @RequestBody Map<String, Object> patch) {
    return Map.of(
        "id",
        commands.editRoom(
            WebInput.principal(a),
            id,
            old ->
                WebInput.merge(
                    mapper,
                    patch,
                    old,
                    Room.class,
                    Set.of("name", "venueId", "capacity", "active"))));
  }

  @PatchMapping("/speakers/{id}")
  public Map<String, Object> speaker(
      Authentication a, @PathVariable UUID id, @RequestBody Map<String, Object> patch) {
    return Map.of(
        "id",
        commands.editSpeaker(
            WebInput.principal(a),
            id,
            old ->
                WebInput.merge(
                    mapper,
                    patch,
                    old,
                    Speaker.class,
                    Set.of("name", "bio", "contactEmail", "active"))));
  }
}
