package ecms.participation.application.ports.dao;

import ecms.participation.application.readmodel.RegistrationGroup;
import ecms.shared.*;
import java.time.Instant;

public interface RegistrationGroupsDao {
  Page<RegistrationGroup> groups(
      Principal actor, boolean history, ReadOptions options, Instant now);
}
