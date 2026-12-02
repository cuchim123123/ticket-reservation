package ecms.modules.participation.infrastructure.persistence.dao;

import static ecms.infrastructure.Sql.time;

import ecms.infrastructure.ProjectionSql;
import ecms.modules.participation.application.ports.dao.InboxDao;
import ecms.modules.participation.application.ports.repositories.InboxRepository;
import ecms.modules.participation.application.readmodel.InboxPage;
import ecms.shared.Principal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcInbox implements InboxDao, InboxRepository {
  private final ProjectionSql sql;

  public JdbcInbox(ProjectionSql sql) {
    this.sql = sql;
  }

  public InboxPage load(Principal actor, boolean unread, int limit, Cursor before) {
    return sql.scoped(
        actor,
        Set.of(),
        () -> {
          var args = new ArrayList<Object>();
          args.add(actor.id());
          if (before != null) {
            args.add(time(before.createdAt()));
            args.add(before.id());
          }
          args.add(limit + 1);
          var rows =
              sql.jdbc()
                  .query(
                      "select id,event_id,type,title,message,created_at,read_at from notifications"
                          + " where user_id=?"
                          + (unread ? " and read_at is null" : "")
                          + (before == null ? "" : " and (created_at,id)<(?,?)")
                          + " order by created_at desc,id desc limit ?",
                      (r, i) ->
                          new InboxPage.Item(
                              r.getObject(1, UUID.class),
                              r.getObject(2, UUID.class),
                              r.getString(3),
                              r.getString(4),
                              r.getString(5),
                              r.getTimestamp(6).toInstant(),
                              r.getTimestamp(7) == null ? null : r.getTimestamp(7).toInstant()),
                      args.toArray());
          boolean more = rows.size() > limit;
          var items = List.copyOf(rows.subList(0, Math.min(rows.size(), limit)));
          var last = more ? items.getLast() : null;
          var next =
              last == null
                  ? null
                  : Base64.getUrlEncoder()
                      .withoutPadding()
                      .encodeToString(
                          (last.createdAt() + "|" + last.id()).getBytes(StandardCharsets.UTF_8));
          return new InboxPage(items, next, more, count(actor.id()));
        });
  }

  public long unread(Principal actor) {
    return sql.scoped(actor, Set.of(), () -> count(actor.id()));
  }

  private long count(UUID user) {
    return sql.jdbc()
        .queryForObject(
            "select count(*) from notifications where user_id=? and read_at is null",
            Long.class,
            user);
  }

  public void markRead(UUID user, List<UUID> ids, Instant now) {
    var args = new ArrayList<Object>();
    args.add(time(now));
    args.add(user);
    args.addAll(ids);
    sql.jdbc()
        .update(
            "update notifications set read_at=greatest(created_at,?) where user_id=? and read_at is"
                + " null and id in ("
                + String.join(",", Collections.nCopies(ids.size(), "?"))
                + ")",
            args.toArray());
  }

  public void markAllRead(UUID user, Instant now) {
    // The statement snapshot only sees committed notices present at the start of this bulk update.
    sql.jdbc()
        .update(
            "update notifications set read_at=greatest(created_at,?) where user_id=? and read_at is"
                + " null",
            time(now),
            user);
  }
}
