package ecms.infrastructure.web;

import ecms.shared.BusinessFailure;
import java.util.*;
import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
public class ErrorAdvice {
  public static int status(String c) {
    return switch (c) {
      case "INVALID_REQUEST" -> 400;
      case "UNAUTHENTICATED", "INVALID_CREDENTIALS" -> 401;
      case "FORBIDDEN", "CSRF_INVALID" -> 403;
      case "NOT_FOUND" -> 404;
      case "INVALID_INPUT" -> 422;
      case "INTERNAL_ERROR" -> 500;
      case "TEMPORARILY_UNAVAILABLE" -> 503;
      default -> 409;
    };
  }

  public static Map<String, Object> body(String code, String message) {
    return Map.of("code", code, "message", message);
  }

  @ExceptionHandler(BusinessFailure.class)
  ResponseEntity<?> business(BusinessFailure e) {
    var out = new LinkedHashMap<String, Object>(body(e.code(), e.getMessage()));
    if (!e.fields().isEmpty()) out.put("fieldErrors", e.fields());
    return ResponseEntity.status(status(e.code())).body(out);
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  ResponseEntity<?> integrity(DataIntegrityViolationException e) {
    String message = e.getMostSpecificCause().getMessage();
    String code =
        message.contains("event_registrations_code_key")
            ? "TEMPORARILY_UNAVAILABLE"
            : message.contains("users_email_key")
                ? "DUPLICATE_EMAIL"
                : message.contains("room_name")
                    ? "DUPLICATE_ROOM"
                    : message.contains("active_registration")
                        ? "ALREADY_REGISTERED"
                        : message.contains("active_reservation")
                            ? "ALREADY_RESERVED"
                            : "INTERNAL_ERROR";
    return ResponseEntity.status(status(code))
        .body(
            body(
                code,
                code.equals("INTERNAL_ERROR")
                    ? "The operation could not be completed."
                    : "This record conflicts with existing data."));
  }

  @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
  ResponseEntity<?> uploadSize(Exception e) {
    return ResponseEntity.unprocessableEntity()
        .body(body("INVALID_INPUT", "Choose an image up to 4 MiB."));
  }

  @ExceptionHandler({
    org.springframework.http.converter.HttpMessageNotReadableException.class,
    org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
    org.springframework.web.multipart.support.MissingServletRequestPartException.class,
    IllegalArgumentException.class
  })
  ResponseEntity<?> shape(Exception e) {
    return ResponseEntity.badRequest().body(body("INVALID_REQUEST", "Review the request fields."));
  }

  @ExceptionHandler(org.springframework.dao.PessimisticLockingFailureException.class)
  ResponseEntity<?> locked(Exception e) {
    return ResponseEntity.status(503)
        .body(body("TEMPORARILY_UNAVAILABLE", "The service is temporarily unavailable."));
  }

  @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
  ResponseEntity<?> missing(Exception e) {
    return ResponseEntity.status(404).body(body("NOT_FOUND", "This resource is unavailable."));
  }

  @ExceptionHandler(
      org.springframework.web.context.request.async.AsyncRequestNotUsableException.class)
  void disconnectedStream() {
    // The response is no longer writable after an SSE client disconnects.
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<?> other(Exception e) {
    org.slf4j.LoggerFactory.getLogger(getClass())
        .error("Request failed [{}]", e.getClass().getSimpleName());
    return ResponseEntity.status(500)
        .body(body("INTERNAL_ERROR", "The operation could not be completed."));
  }
}
