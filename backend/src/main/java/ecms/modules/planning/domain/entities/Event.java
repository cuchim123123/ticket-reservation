package ecms.modules.planning.domain.entities;

import static ecms.shared.BusinessFailure.*;

import ecms.modules.planning.domain.policies.EventAvailability;
import ecms.modules.planning.domain.valueobjects.EventDetails;
import ecms.shared.EventStatus;
import ecms.shared.SessionStatus;
import java.time.Instant;
import java.util.*;

public final class Event {
  private final UUID id;
  private final UUID organizerId;
  private EventDetails details;
  private EventStatus status;
  private Instant publishedAt;

  private Event(
      UUID id, UUID organizerId, EventDetails details, String status, Instant publishedAt) {
    require(
        id != null
            && organizerId != null
            && details != null
            && status != null
            && Set.of("DRAFT", "PUBLISHED", "ONGOING", "COMPLETED", "CANCELLED").contains(status),
        "INVALID_INPUT",
        "Invalid event state.");
    require(
        status.equals("DRAFT")
            ? publishedAt == null
            : status.equals("CANCELLED") || publishedAt != null,
        "INVALID_INPUT",
        "Invalid publication history.");
    require(
        publishedAt == null || publishedAt.isBefore(details.startsAt()),
        "INVALID_INPUT",
        "Invalid publication time.");
    this.id = id;
    this.organizerId = organizerId;
    this.details = details;
    this.status = EventStatus.parse(status);
    this.publishedAt = publishedAt;
  }

  public static Event draft(UUID owner, EventDetails details) {
    return new Event(UUID.randomUUID(), owner, details, "DRAFT", null);
  }

  public static Event restore(
      UUID id, UUID owner, EventDetails details, String status, Instant publishedAt) {
    return new Event(id, owner, details, status, publishedAt);
  }

  public void requireOwner(UUID actor) {
    if (!organizerId.equals(actor)) throw missing();
  }

  public boolean terminal() {
    return availability().terminal();
  }

  private EventAvailability availability() {
    return new EventAvailability(status, details.startsAt(), details.endsAt());
  }

  public void requireEditable(Instant now) {
    require(availability().editable(now), "INVALID_STATE", "This event is closed for editing.");
  }

  public void revise(EventDetails proposed, int confirmed, List<Session> programme, Instant now) {
    requireEditable(now);
    require(
        publishedAt == null
            || details.startsAt().equals(proposed.startsAt())
                && details.endsAt().equals(proposed.endsAt())
                && details.timezone().equals(proposed.timezone()),
        "INVALID_STATE",
        "Event dates and timezone are frozen.");
    require(
        proposed.capacity() >= confirmed,
        "INVALID_INPUT",
        "Capacity is below confirmed registrations.");
    require(
        programme.stream()
            .filter(s -> s.status() == SessionStatus.SCHEDULED)
            .allMatch(s -> proposed.range().contains(s.range())),
        "INVALID_INPUT",
        "A scheduled session falls outside the proposed event.");
    details = proposed;
  }

  public void publish(List<Session> programme, Instant now) {
    require(availability().publishable(now), "INVALID_STATE", "Publish a draft before its start.");
    var live = programme.stream().filter(s -> s.status() != SessionStatus.CANCELLED).toList();
    require(
        !live.isEmpty() && live.stream().allMatch(s -> s.status() == SessionStatus.SCHEDULED),
        "INVALID_STATE",
        "Schedule all active sessions before publication.");
    status = EventStatus.PUBLISHED;
    publishedAt = now;
  }

  public void start(Instant now) {
    require(availability().startable(now), "INVALID_STATE", "Start during the event interval.");
    status = EventStatus.ONGOING;
  }

  public void complete(Instant now) {
    require(availability().completable(now), "INVALID_STATE", "Complete at or after event end.");
    status = EventStatus.COMPLETED;
  }

  public boolean cancel(Instant now) {
    if (status == EventStatus.CANCELLED) return false;
    require(
        availability().cancellable(now), "INVALID_STATE", "This event cannot be cancelled now.");
    status = EventStatus.CANCELLED;
    return true;
  }

  public UUID id() {
    return id;
  }

  public UUID organizerId() {
    return organizerId;
  }

  public EventDetails details() {
    return details;
  }

  public EventStatus status() {
    return status;
  }

  public Instant publishedAt() {
    return publishedAt;
  }
}
