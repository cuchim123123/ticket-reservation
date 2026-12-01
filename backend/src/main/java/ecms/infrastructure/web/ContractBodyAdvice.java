package ecms.infrastructure.web;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.*;
import ecms.shared.BusinessFailure;
import jakarta.servlet.http.HttpServletRequest;
import java.io.*;
import java.lang.reflect.Type;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.core.MethodParameter;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;

/**
 * Validates the wire boundary from the versioned contract before Jackson constructs an input
 * record.
 */
@ControllerAdvice
public class ContractBodyAdvice extends RequestBodyAdviceAdapter {
  private record Route(String method, Pattern path, JsonSchema schema) {}

  private final List<Route> routes = new ArrayList<>();
  private final ObjectMapper mapper;
  private final HttpServletRequest request;

  public ContractBodyAdvice(ObjectMapper mapper, HttpServletRequest request) throws IOException {
    this.mapper = mapper;
    this.request = request;
    JsonNode contract =
        mapper.readTree(new ClassPathResource("contracts/openapi.json").getInputStream());
    JsonNode definitions =
        mapper.readTree(
            contract
                .at("/components/schemas")
                .toString()
                .replace("#/components/schemas/", "#/$defs/"));
    emailSyntax(definitions);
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
                          JsonNode schema =
                              operation
                                  .getValue()
                                  .at("/requestBody/content/application~1json/schema");
                          if (!schema.isMissingNode()) {
                            ObjectNode document = mapper.createObjectNode();
                            document.set("$defs", definitions);
                            ObjectNode selected = (ObjectNode) schema.deepCopy();
                            if (selected.has("$ref"))
                              selected.put(
                                  "$ref",
                                  selected
                                      .get("$ref")
                                      .asText()
                                      .replace("#/components/schemas/", "#/$defs/"));
                            document.setAll(selected);
                            String regex = path.getKey().replaceAll("\\{[^}]+}", "[^/]+");
                            routes.add(
                                new Route(
                                    operation.getKey().toUpperCase(Locale.ROOT),
                                    Pattern.compile("^/api/v1" + regex + "$"),
                                    factory.getSchema(document, config)));
                          }
                        }));
  }

  private static void emailSyntax(JsonNode node) {
    if (node instanceof ObjectNode object && object.path("format").asText().equals("email")) {
      // Reserved .test addresses are valid fixture addresses. No DNS or TLD catalogue is part of
      // email validation.
      object.remove("format");
      object.put("pattern", "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    }
    if (node.isContainerNode()) node.forEach(ContractBodyAdvice::emailSyntax);
  }

  @Override
  public boolean supports(
      MethodParameter parameter, Type type, Class<? extends HttpMessageConverter<?>> converter) {
    return true;
  }

  @Override
  public HttpInputMessage beforeBodyRead(
      HttpInputMessage input,
      MethodParameter parameter,
      Type type,
      Class<? extends HttpMessageConverter<?>> converter)
      throws IOException {
    byte[] bytes = input.getBody().readAllBytes();
    JsonNode body;
    try {
      body = mapper.readTree(bytes);
      BusinessFailure.require(body != null, "INVALID_REQUEST", "A JSON request body is required.");
    } catch (Exception e) {
      throw new BusinessFailure("INVALID_REQUEST", "Use a valid JSON request.");
    }
    for (var route : routes)
      if (route.method().equals(request.getMethod())
          && route.path().matcher(request.getRequestURI()).matches()) {
        var failures = route.schema().validate(body);
        if (!failures.isEmpty()) {
          Map<String, List<String>> fields = new LinkedHashMap<>();
          for (var failure : failures)
            fields
                .computeIfAbsent(failure.getInstanceLocation().toString(), key -> new ArrayList<>())
                .add("Review this field (" + failure.getType() + ").");
          boolean shape =
              failures.stream()
                  .anyMatch(
                      f ->
                          Set.of("type", "required", "additionalProperties", "minProperties")
                              .contains(f.getType()));
          throw new BusinessFailure(
              shape ? "INVALID_REQUEST" : "INVALID_INPUT", "Review the request fields.", fields);
        }
      }
    return new HttpInputMessage() {
      public InputStream getBody() {
        return new ByteArrayInputStream(bytes);
      }

      public HttpHeaders getHeaders() {
        return input.getHeaders();
      }
    };
  }
}
