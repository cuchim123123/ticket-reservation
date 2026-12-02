package ecms.modules.planning.infrastructure.persistence.repositories;

import static ecms.infrastructure.Sql.*;

import ecms.modules.planning.application.ports.repositories.CatalogStore;
import ecms.modules.planning.domain.entities.Catalogue.*;
import ecms.shared.BusinessFailure;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;

public final class JdbcCatalogStore implements CatalogStore {
  private final JdbcTemplate jdbc;

  public JdbcCatalogStore(JdbcTemplate j) {
    jdbc = j;
  }

  public Venue venue(UUID id, boolean lock) {
    return jdbc
        .query(
            "select * from venues where id=?" + (lock ? " for no key update" : ""),
            (r, n) ->
                new Venue(
                    uuid(r, "id"),
                    r.getString("name"),
                    r.getString("address"),
                    r.getBoolean("active")),
            id)
        .stream()
        .findFirst()
        .orElseThrow(BusinessFailure::missing);
  }

  public Room room(UUID id, boolean lock) {
    return jdbc
        .query(
            "select * from rooms where id=?" + (lock ? " for no key update" : ""),
            (r, n) ->
                new Room(
                    uuid(r, "id"),
                    uuid(r, "venue_id"),
                    r.getString("name"),
                    r.getInt("capacity"),
                    r.getBoolean("active")),
            id)
        .stream()
        .findFirst()
        .orElseThrow(BusinessFailure::missing);
  }

  public Speaker speaker(UUID id, boolean lock) {
    return jdbc
        .query(
            "select * from speakers where id=?" + (lock ? " for no key update" : ""),
            (r, n) ->
                new Speaker(
                    uuid(r, "id"),
                    r.getString("name"),
                    r.getString("bio"),
                    r.getString("contact_email"),
                    r.getBoolean("active")),
            id)
        .stream()
        .findFirst()
        .orElseThrow(BusinessFailure::missing);
  }

  public boolean activeRooms(UUID v) {
    return jdbc.queryForObject(
        "select exists(select 1 from rooms where venue_id=? and active)", Boolean.class, v);
  }

  public boolean incompatible(Room r, Instant now) {
    return jdbc.queryForObject(
        "select exists(select 1 from sessions s join events e on e.id=s.event_id where s.room_id=?"
            + " and s.status='SCHEDULED' and e.status<>'CANCELLED' and s.ends_at>? and (not ? or"
            + " s.capacity>?))",
        Boolean.class,
        r.id(),
        time(now),
        r.active(),
        r.capacity());
  }

  public boolean allocated(UUID s, Instant now) {
    return jdbc.queryForObject(
        "select exists(select 1 from session_speakers x join sessions s on s.id=x.session_id join"
            + " events e on e.id=s.event_id where x.speaker_id=? and s.status='SCHEDULED' and"
            + " e.status<>'CANCELLED' and s.ends_at>?)",
        Boolean.class,
        s,
        time(now));
  }

  public void save(Venue v) {
    jdbc.update(
        "insert into venues values(?,?,?,?) on conflict(id) do update set"
            + " name=excluded.name,address=excluded.address,active=excluded.active",
        v.id(),
        v.name(),
        v.address(),
        v.active());
  }

  public void save(Room r) {
    jdbc.update(
        "insert into rooms values(?,?,?,?,?) on conflict(id) do update set"
            + " name=excluded.name,capacity=excluded.capacity,active=excluded.active",
        r.id(),
        r.venueId(),
        r.name(),
        r.capacity(),
        r.active());
  }

  public void save(Speaker s) {
    jdbc.update(
        "insert into speakers values(?,?,?,?,?) on conflict(id) do update set"
            + " name=excluded.name,bio=excluded.bio,contact_email=excluded.contact_email,active=excluded.active",
        s.id(),
        s.name(),
        s.bio(),
        s.contactEmail(),
        s.active());
  }
}
