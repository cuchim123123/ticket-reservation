package ecms.modules.planning.infrastructure.persistence.repositories;

import ecms.modules.planning.application.model.EventCover;
import ecms.modules.planning.application.ports.dao.EventCoverDao;
import ecms.modules.planning.application.ports.repositories.EventCoverRepository;
import ecms.shared.BusinessFailure;
import ecms.shared.Principal;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

public final class JdbcEventCovers implements EventCoverRepository, EventCoverDao {
  private final JdbcTemplate jdbc;

  public JdbcEventCovers(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public void replace(UUID eventId, EventCover cover) {
    jdbc.update(
        """
insert into event_covers(event_id,revision,media_type,image) values(?,?,?,?)
on conflict(event_id) do update set revision=excluded.revision,media_type=excluded.media_type,image=excluded.image
""",
        eventId,
        UUID.randomUUID(),
        cover.mediaType(),
        cover.image());
  }

  public void remove(UUID eventId) {
    jdbc.update("delete from event_covers where event_id=?", eventId);
  }

  public EventCover findVisible(UUID eventId, Principal viewer) {
    var id = viewer == null ? null : viewer.id();
    var version = viewer == null ? null : viewer.sessionVersion();
    return jdbc
        .query(
            """
select c.media_type,c.image from event_covers c join events e on e.id=c.event_id where e.id=?
  and (e.status in ('PUBLISHED','ONGOING','COMPLETED') or exists(
    select 1 from users u where u.id=? and u.active and u.session_version=? and (
      (u.role_code='ORGANIZER' and u.id=e.organizer_id)
      or (u.role_code='STAFF' and exists (select 1 from event_staff_assignments a where a.event_id=e.id and a.user_id=u.id))
      or (u.role_code='ATTENDEE' and (exists (select 1 from event_registrations r where r.event_id=e.id and r.attendee_id=u.id)
        or (e.status='CANCELLED' and e.published_at is not null and (
          exists (select 1 from event_subscriptions f where f.event_id=e.id and f.user_id=u.id)
          or exists (select 1 from notifications n where n.event_id=e.id and n.user_id=u.id and n.type='EVENT_CANCELLED'))))))))
""",
            (r, i) -> new EventCover(r.getString("media_type"), r.getBytes("image")),
            eventId,
            id,
            version)
        .stream()
        .findFirst()
        .orElseThrow(BusinessFailure::missing);
  }
}
