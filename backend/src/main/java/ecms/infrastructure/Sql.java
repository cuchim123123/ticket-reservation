package ecms.infrastructure;

import java.sql.*;
import java.time.*;
import java.util.*;

public final class Sql {
  private Sql() {}

  public static Instant instant(ResultSet r, String c) throws SQLException {
    var t = r.getTimestamp(c);
    return t == null ? null : t.toInstant();
  }

  public static UUID uuid(ResultSet r, String c) throws SQLException {
    return r.getObject(c, UUID.class);
  }

  public static Object time(Instant t) {
    return t == null ? null : Timestamp.from(t);
  }

  public static String marks(int n) {
    return String.join(",", Collections.nCopies(n, "?"));
  }
}
