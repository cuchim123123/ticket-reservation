package ecms.planning.application;

import ecms.shared.*;
import java.util.*;

public interface PlanningRead {
  Page<Map<String, Object>> events(Principal principal, String audience, ReadOptions options);

  Map<String, Object> detail(Principal principal, String audience, UUID eid);

  Page<Map<String, Object>> catalogue(Principal principal, String kind, ReadOptions options);

  Map<String, Object> catalogueItem(Principal principal, String kind, UUID id);

  Page<Map<String, Object>> sessions(Principal principal, UUID eid, ReadOptions options);

  Map<String, Object> session(Principal principal, UUID eid, UUID sid);

  Page<Map<String, Object>> staff(
      Principal principal, UUID eid, boolean eligible, ReadOptions options);
}
