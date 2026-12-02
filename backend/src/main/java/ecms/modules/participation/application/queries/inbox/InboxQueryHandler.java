package ecms.modules.participation.application.queries.inbox;

import ecms.modules.participation.application.ports.dao.InboxDao;
import ecms.modules.participation.application.readmodel.InboxPage;
import ecms.shared.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;

public final class InboxQueryHandler {
  private final InboxDao dao;

  public InboxQueryHandler(InboxDao dao) {
    this.dao = dao;
  }

  public InboxPage execute(InboxQuery input) {
    BusinessFailure.require(
        input.limit() > 0 && input.limit() <= 50,
        "INVALID_REQUEST",
        "Choose up to 50 notifications.");
    return dao.load(input.actor(), input.unread(), input.limit(), decode(input.cursor()));
  }

  static InboxDao.Cursor decode(String cursor) {
    if (cursor == null) return null;
    try {
      if (cursor.length() > 100) throw new IllegalArgumentException();
      String decoded = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
      var parts = decoded.split("\\|", -1);
      if (parts.length != 2) throw new IllegalArgumentException();
      return new InboxDao.Cursor(Instant.parse(parts[0]), UUID.fromString(parts[1]));
    } catch (IllegalArgumentException | java.time.DateTimeException e) {
      throw new BusinessFailure("INVALID_REQUEST", "Invalid notification cursor.");
    }
  }
}
