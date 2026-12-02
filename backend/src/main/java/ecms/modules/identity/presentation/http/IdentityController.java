package ecms.modules.identity.presentation.http;

import ecms.modules.identity.application.commands.login.LoginCommand;
import ecms.modules.identity.application.commands.login.LoginHandler;
import ecms.modules.identity.application.queries.currentuser.CurrentUserQuery;
import ecms.modules.identity.application.queries.currentuser.CurrentUserQueryHandler;
import ecms.modules.identity.application.readmodel.UserView;
import ecms.infrastructure.web.WebInput;
import ecms.shared.BusinessFailure;
import jakarta.servlet.http.*;
import java.util.*;
import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.*;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class IdentityController {
  private final ApplicationAvailability availability;
  private final LoginHandler login;
  private final CurrentUserQueryHandler currentUser;
  private final HttpSessionSecurityContextRepository contexts;
  private final HttpSessionCsrfTokenRepository csrf;

  public IdentityController(
      LoginHandler login,
      CurrentUserQueryHandler currentUser,
      HttpSessionSecurityContextRepository contexts,
      HttpSessionCsrfTokenRepository csrf,
      ApplicationAvailability availability) {
    this.login = login;
    this.currentUser = currentUser;
    this.contexts = contexts;
    this.csrf = csrf;
    this.availability = availability;
  }

  public record Login(String email, String password) {}

  @GetMapping("/auth/csrf")
  public Map<String, Object> csrf(CsrfToken token) {
    BusinessFailure.require(
        availability.getReadinessState() == ReadinessState.ACCEPTING_TRAFFIC,
        "TEMPORARILY_UNAVAILABLE",
        "ECMS is starting. Try again shortly.");
    return Map.of("token", token.getToken(), "headerName", token.getHeaderName());
  }

  @PostMapping("/auth/login")
  public UserView login(@RequestBody Login input, HttpServletRequest req, HttpServletResponse res) {
    var p = login.execute(new LoginCommand(input.email(), input.password()));
    req.getSession(true);
    req.changeSessionId();
    var context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(new UsernamePasswordAuthenticationToken(p, null, List.of()));
    SecurityContextHolder.setContext(context);
    contexts.saveContext(context, req, res);
    csrf.saveToken(null, req, res);
    return currentUser.execute(new CurrentUserQuery(p));
  }

  @PostMapping("/auth/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void logout(Authentication auth, HttpServletRequest req, HttpServletResponse res) {
    currentUser.execute(new CurrentUserQuery(WebInput.principal(auth)));
    csrf.saveToken(null, req, res);
    if (req.getSession(false) != null) req.getSession(false).invalidate();
    SecurityContextHolder.clearContext();
    var cookie = new Cookie("JSESSIONID", "");
    cookie.setPath("/");
    cookie.setMaxAge(0);
    cookie.setHttpOnly(true);
    res.addCookie(cookie);
  }
}
