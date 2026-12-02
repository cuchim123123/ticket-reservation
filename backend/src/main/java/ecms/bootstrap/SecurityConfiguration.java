package ecms.bootstrap;

import com.fasterxml.jackson.databind.ObjectMapper;
import ecms.modules.identity.application.publicapi.IdentityAccess;
import ecms.infrastructure.web.ErrorAdvice;
import ecms.shared.BusinessFailure;
import ecms.shared.Principal;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.time.Clock;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.*;
import org.springframework.security.web.context.*;
import org.springframework.security.web.csrf.*;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class SecurityConfiguration {
  @Bean
  HttpSessionCsrfTokenRepository csrfRepository() {
    return new HttpSessionCsrfTokenRepository();
  }

  @Bean
  HttpSessionSecurityContextRepository contextRepository() {
    return new HttpSessionSecurityContextRepository();
  }

  @Bean
  SecurityFilterChain security(
      HttpSecurity http,
      HttpSessionCsrfTokenRepository csrf,
      HttpSessionSecurityContextRepository contexts,
      IdentityAccess identity,
      ObjectMapper mapper,
      Clock clock)
      throws Exception {
    final String contractVersion;
    try (var file =
        new org.springframework.core.io.ClassPathResource("contracts/openapi.json")
            .getInputStream()) {
      contractVersion = mapper.readTree(file).at("/info/version").asText();
    }
    http.csrf(
        c ->
            c.csrfTokenRepository(csrf)
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()));
    http.securityContext(c -> c.securityContextRepository(contexts));
    http.authorizeHttpRequests(
        a ->
            a.requestMatchers("/api/v1/users", "/api/v1/users/**")
                .hasRole("ADMIN")
                .requestMatchers(
                    "/api/v1/organizer/**",
                    "/api/v1/venues",
                    "/api/v1/venues/**",
                    "/api/v1/rooms",
                    "/api/v1/rooms/**",
                    "/api/v1/speakers",
                    "/api/v1/speakers/**")
                .hasRole("ORGANIZER")
                .requestMatchers("/api/v1/me/notifications", "/api/v1/me/notifications/**")
                .authenticated()
                .requestMatchers("/api/v1/me/**")
                .hasRole("ATTENDEE")
                .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/v1/operations/**")
                .hasRole("STAFF")
                .requestMatchers("/api/v1/operations/**")
                .hasAnyRole("ORGANIZER", "STAFF")
                .requestMatchers("/api/v1/auth/me", "/api/v1/auth/logout", "/api/v1/auth/profile")
                .authenticated()
                .anyRequest()
                .permitAll());
    http.formLogin(c -> c.disable())
        .httpBasic(c -> c.disable())
        .logout(c -> c.disable())
        .requestCache(c -> c.disable());
    http.exceptionHandling(
        c ->
            c.authenticationEntryPoint(
                    (req, res, e) -> {
                      res.setStatus(401);
                      res.setContentType("application/json");
                      mapper.writeValue(
                          res.getOutputStream(),
                          ErrorAdvice.body("UNAUTHENTICATED", "Sign in to continue."));
                    })
                .accessDeniedHandler(
                    (req, res, e) -> {
                      res.setStatus(403);
                      res.setContentType("application/json");
                      mapper.writeValue(
                          res.getOutputStream(),
                          e instanceof CsrfException
                              ? ErrorAdvice.body(
                                  "CSRF_INVALID", "Refresh the security token and resubmit.")
                              : ErrorAdvice.body(
                                  "FORBIDDEN", "Your current role cannot access this operation."));
                    }));
    http.addFilterAfter(
        new OncePerRequestFilter() {
          protected void doFilterInternal(
              HttpServletRequest req, HttpServletResponse res, FilterChain chain)
              throws ServletException, IOException {
            res.setHeader("X-ECMS-Time", clock.instant().toString());
            res.setHeader("X-ECMS-Contract-Version", contractVersion);
            res.setHeader("Cache-Control", "no-store");
            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof Principal p) {
              try {
                var actor = identity.current(p);
                SecurityContextHolder.getContext()
                    .setAuthentication(
                        new UsernamePasswordAuthenticationToken(
                            p,
                            null,
                            java.util.List.of(new SimpleGrantedAuthority("ROLE_" + actor.role()))));
              } catch (BusinessFailure e) {
                if (req.getSession(false) != null) req.getSession(false).invalidate();
                SecurityContextHolder.clearContext();
              }
            }
            chain.doFilter(req, res);
          }
        },
        SecurityContextHolderFilter.class);
    return http.build();
  }
}
