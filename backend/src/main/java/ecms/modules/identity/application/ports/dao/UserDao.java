package ecms.modules.identity.application.ports.dao;

import ecms.modules.identity.application.readmodel.UserView;
import ecms.shared.Page;
import ecms.shared.Principal;
import ecms.shared.ReadOptions;
import java.time.*;
import java.util.*;

public interface UserDao {
  UserView currentUser(Principal actor);

  Page<UserView> listUsers(Principal actor, ReadOptions options);

  UserView getUser(Principal actor, UUID uid);
}
