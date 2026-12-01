package ecms.identity.adapter.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import ecms.identity.application.*;
import ecms.infrastructure.web.WebInput;
import ecms.shared.*;
import jakarta.servlet.http.*;
import java.util.*;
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
  private final AccountCommands commands;
  private final IdentityRead read;
  private final ObjectMapper mapper;
  private final HttpSessionSecurityContextRepository contexts;
  private final HttpSessionCsrfTokenRepository csrf;

  public IdentityController(
      AccountCommands c,
      IdentityRead r,
      ObjectMapper m,
      HttpSessionSecurityContextRepository ctx,
      HttpSessionCsrfTokenRepository csrf) {
    commands = c;
    read = r;
    mapper = m;
    contexts = ctx;
    this.csrf = csrf;
  }

  public record Login(String email, String password) {}

  @GetMapping("/auth/csrf")
  public Map<String, Object> csrf(CsrfToken token) {
    return Map.of("token", token.getToken(), "headerName", token.getHeaderName());
  }

  @PostMapping("/auth/login")
  public Map<String, Object> login(
      @RequestBody Login input, HttpServletRequest req, HttpServletResponse res) {
    var p = commands.login(input.email(), input.password());
    req.getSession(true);
    req.changeSessionId();
    var context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(new UsernamePasswordAuthenticationToken(p, null, List.of()));
    SecurityContextHolder.setContext(context);
    contexts.saveContext(context, req, res);
    csrf.saveToken(null, req, res);
    return read.me(p);
  }

  @PostMapping("/auth/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void logout(Authentication auth, HttpServletRequest req, HttpServletResponse res) {
    read.me(WebInput.principal(auth));
    csrf.saveToken(null, req, res);
    if (req.getSession(false) != null) req.getSession(false).invalidate();
    SecurityContextHolder.clearContext();
    var cookie = new Cookie("JSESSIONID", "");
    cookie.setPath("/");
    cookie.setMaxAge(0);
    cookie.setHttpOnly(true);
    res.addCookie(cookie);
  }

  @GetMapping("/auth/me")
  public Map<String, Object> me(Authentication a) {
    return read.me(WebInput.principal(a));
  }

  @GetMapping("/users")
  public Page<Map<String, Object>> users(Authentication a, @RequestParam Map<String, String> q) {
    return read.users(WebInput.principal(a), WebInput.options(q, "displayName"));
  }

  @GetMapping("/users/{id}")
  public Map<String, Object> user(Authentication a, @PathVariable UUID id) {
    return read.user(WebInput.principal(a), id);
  }

  @PostMapping("/users")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> create(Authentication a, @RequestBody AccountCommands.Input input) {
    return Map.of("id", commands.save(WebInput.principal(a), null, input));
  }

  @PatchMapping("/users/{id}")
  public Map<String, Object> edit(
      Authentication a, @PathVariable UUID id, @RequestBody Map<String, Object> patch) {
    return Map.of(
        "id",
        commands.edit(
            WebInput.principal(a),
            id,
            old ->
                WebInput.merge(
                    mapper,
                    patch,
                    old,
                    AccountCommands.Input.class,
                    Set.of("email", "displayName", "role", "active"))));
  }
}
