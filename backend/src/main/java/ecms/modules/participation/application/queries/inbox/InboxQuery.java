package ecms.modules.participation.application.queries.inbox;

import ecms.shared.*;
import java.util.*;

public record InboxQuery(Principal actor, boolean unread, int limit, String cursor) {}
