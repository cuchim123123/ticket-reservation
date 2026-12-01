package ecms.infrastructure;

import com.fasterxml.jackson.databind.ObjectMapper;
import ecms.shared.Page;
import java.util.*;

public final class ProjectionMapper {
  private final ObjectMapper mapper;

  public ProjectionMapper(ObjectMapper mapper) {
    this.mapper = mapper;
  }

  public <T> T one(Map<String, Object> row, Class<T> type) {
    return mapper.convertValue(row, type);
  }

  public <T> Page<T> page(Page<Map<String, Object>> page, Class<T> type) {
    return new Page<>(
        page.items().stream().map(r -> one(r, type)).toList(),
        page.page(),
        page.pageSize(),
        page.total());
  }
}
