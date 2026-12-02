package ecms.modules.participation.application.queries.unreadcount;

import ecms.modules.participation.application.ports.dao.InboxDao;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public final class UnreadCountQueryHandler {
  private final InboxDao dao;

  public UnreadCountQueryHandler(InboxDao dao) {
    this.dao = dao;
  }

  public UnreadCountQueryHandler.Result execute(UnreadCountQuery input) {
    return new Result(dao.unread(input.actor()));
  }

  public record Result(long unreadCount) {}
}
