package ecms.modules.participation.infrastructure.persistence.repositories;

import static ecms.infrastructure.Sql.time;

import ecms.modules.participation.application.ports.repositories.SubscriptionRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcSubscriptions implements SubscriptionRepository {
  private final JdbcTemplate jdbc;

  public JdbcSubscriptions(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public boolean contains(UUID user, UUID event) {
    return Boolean.TRUE.equals(
        jdbc.queryForObject(
            "select exists(select 1 from event_subscriptions where user_id=? and event_id=?)",
            Boolean.class,
            user,
            event));
  }

  public void subscribe(UUID user, UUID event, Instant since) {
    jdbc.update(
        "insert into event_subscriptions(user_id,event_id,subscribed_at) values(?,?,?) on conflict"
            + " do nothing",
        user,
        event,
        time(since));
  }

  public void unsubscribe(UUID user, UUID event) {
    jdbc.update("delete from event_subscriptions where user_id=? and event_id=?", user, event);
  }
}
