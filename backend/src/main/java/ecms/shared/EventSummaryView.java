package ecms.shared;

import java.util.List;

public record EventSummaryView(EventView event, List<String> venues, Integer confirmed) {
  public EventSummaryView {
    venues = List.copyOf(venues);
  }
}
