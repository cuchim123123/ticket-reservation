package ecms.infrastructure.web;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.*;
import ecms.shared.BusinessFailure;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public final class ContractParameters implements HandlerInterceptor {
  private record Route(String method, Pattern path, ObjectNode properties, JsonSchema schema) {}

  private final List<Route> routes = new ArrayList<>();
  private final ObjectMapper mapper;

  public ContractParameters(ObjectMapper mapper) throws IOException {
    this.mapper = mapper;
    JsonNode contract =
        mapper.readTree(new ClassPathResource("contracts/openapi.json").getInputStream());
    var factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012);
    var config = SchemaValidatorsConfig.builder().formatAssertionsEnabled(true).build();
    contract
        .get("paths")
        .fields()
        .forEachRemaining(
            path ->
                path.getValue()
                    .fields()
                    .forEachRemaining(
                        operation -> {
                          ObjectNode document = mapper.createObjectNode();
                          document.put("type", "object");
                          document.put("additionalProperties", false);
                          ObjectNode properties = document.putObject("properties");
                          for (var parameter : operation.getValue().path("parameters"))
                            if (parameter.path("in").asText().equals("query"))
                              properties.set(
                                  parameter.get("name").asText(), parameter.get("schema"));
                          routes.add(
                              new Route(
                                  operation.getKey().toUpperCase(Locale.ROOT),
                                  Pattern.compile(
                                      "^/api/v1"
                                          + path.getKey().replaceAll("\\{[^}]+}", "[^/]+")
                                          + "$"),
                                  properties,
                                  factory.getSchema(document, config)));
                        }));
  }

  @Override
  public boolean preHandle(
      HttpServletRequest request, HttpServletResponse response, Object handler) {
    for (var route : routes)
      if (route.method().equals(request.getMethod())
          && route.path().matcher(request.getRequestURI()).matches()) {
        ObjectNode input = mapper.createObjectNode();
        request
            .getParameterMap()
            .forEach(
                (key, values) -> {
                  BusinessFailure.require(
                      values.length == 1, "INVALID_REQUEST", "Provide each query parameter once.");
                  var property = route.properties().path(key);
                  String value = values[0];
                  try {
                    switch (property.path("type").asText()) {
                      case "integer" -> input.put(key, Integer.parseInt(value));
                      case "boolean" -> {
                        BusinessFailure.require(
                            value.equals("true") || value.equals("false"),
                            "INVALID_REQUEST",
                            "Use a boolean filter.");
                        input.put(key, Boolean.parseBoolean(value));
                      }
                      default -> input.put(key, value);
                    }
                  } catch (NumberFormatException e) {
                    throw new BusinessFailure("INVALID_REQUEST", "Use an integer query parameter.");
                  }
                });
        BusinessFailure.require(
            route.schema().validate(input).isEmpty(),
            "INVALID_REQUEST",
            "Review the query parameters.");
        return true;
      }
    return true;
  }
}
