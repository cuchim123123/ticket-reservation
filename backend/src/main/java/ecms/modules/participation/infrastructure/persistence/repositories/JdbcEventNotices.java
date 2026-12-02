package ecms.modules.participation.infrastructure.persistence.repositories;

import static ecms.infrastructure.Sql.time;

import ecms.modules.participation.application.InboxChanged;
import ecms.modules.participation.application.ports.repositories.EventNoticeRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcEventNotices implements EventNoticeRepository {
  private final JdbcTemplate jdbc;
  private final ApplicationEventPublisher publisher;

  public JdbcEventNotices(JdbcTemplate jdbc, ApplicationEventPublisher publisher) {
    this.jdbc = jdbc;
    this.publisher = publisher;
  }

  public void clearPending(UUID event) {
    jdbc.update("delete from event_reminder_jobs where event_id=? and completed_at is null", event);
  }

  public void schedule(UUID event, Instant start, String type, Instant due, Instant usefulUntil) {
    jdbc.update(
        "insert into event_reminder_jobs(event_id,scheduled_start,type,due_at,useful_until) values"
            + " (?,?,?,?,?) on conflict do nothing",
        event,
        time(start),
        type,
        time(due),
        time(usefulUntil));
  }

  public void recordTransition(UUID event, String type, Instant now) {
    // Insert the durable inbox records while the event lock still protects recipient membership.
    insert(event, type, event + ":" + type, now, null);
  }

  public boolean processReminder(Instant now) {
    var events =
        jdbc.queryForList(
            """
            select e.id from events e where exists (select 1 from event_reminder_jobs j
              where j.event_id=e.id and j.completed_at is null and j.due_at<=?)
            order by e.id limit 1 for update of e skip locked
            """,
            UUID.class,
            time(now));
    if (events.isEmpty()) return false;
    UUID event = events.getFirst();
    var jobs =
        jdbc.query(
            """
            select j.type,j.scheduled_start,j.due_at,j.useful_until,
                   (e.status='PUBLISHED' and e.starts_at=j.scheduled_start) as current
            from event_reminder_jobs j join events e on e.id=j.event_id
            where j.event_id=? and j.completed_at is null and j.due_at<=? order by j.due_at limit 1
            """,
            (r, i) ->
                new Reminder(
                    r.getString(1),
                    r.getTimestamp(2).toInstant(),
                    r.getTimestamp(3).toInstant(),
                    r.getTimestamp(4).toInstant(),
                    r.getBoolean(5)),
            event,
            time(now));
    if (jobs.isEmpty()) return true;
    var job = jobs.getFirst();
    if (job.current() && now.isBefore(job.usefulUntil()))
      insert(event, job.type(), event + ":" + job.type() + ":" + job.start(), now, job.due());
    jdbc.update(
        "update event_reminder_jobs set completed_at=? where event_id=? and scheduled_start=? and"
            + " type=?",
        time(now),
        event,
        time(job.start()),
        job.type());
    return true;
  }

  private record Reminder(
      String type, Instant start, Instant due, Instant usefulUntil, boolean current) {}

  private void insert(UUID event, String type, String key, Instant now, Instant cutoff) {
    String message =
        switch (type) {
          case "EVENT_STARTED" -> "The event has started.";
          case "EVENT_CANCELLED" -> "The event has been cancelled.";
          default -> null;
        };
    int inserted =
        jdbc.update(
            """
with recipients as (
  select attendee_id as id from event_registrations where event_id=? and status='CONFIRMED'
     and (?::timestamptz is null or registered_at<?)
  union
  select user_id as id from event_subscriptions where event_id=?
     and (?::timestamptz is null or subscribed_at<?)
)
insert into notifications(id,user_id,event_id,type,title,message,created_at,dedupe_key)
select gen_random_uuid(),u.id,e.id,?,e.title,
    coalesce(?,'Scheduled for ' || to_char(e.starts_at at time zone e.timezone,'DD Mon YYYY HH24:MI') || ' (' || e.timezone || ').'),?,?
from recipients r join users u on u.id=r.id and u.active cross join events e where e.id=?
on conflict(user_id,dedupe_key) do nothing
""",
            event,
            cutoff == null ? null : time(cutoff),
            cutoff == null ? null : time(cutoff),
            event,
            cutoff == null ? null : time(cutoff),
            cutoff == null ? null : time(cutoff),
            type,
            message,
            time(now),
            key,
            event);
    if (inserted > 0) publisher.publishEvent(new InboxChanged());
  }
}
