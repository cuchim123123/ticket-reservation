package ecms.bootstrap;

import ecms.modules.identity.application.ActiveReferences;
import ecms.modules.identity.application.IdentityService;
import ecms.modules.identity.application.LoginAttempts;
import ecms.modules.identity.application.PasswordHasher;
import ecms.modules.identity.application.ports.repositories.AccountStore;
import ecms.modules.identity.application.publicapi.IdentityAccess;
import ecms.modules.identity.infrastructure.persistence.dao.JdbcIdentityRead;
import ecms.modules.identity.infrastructure.persistence.repositories.JdbcAccountStore;
import ecms.infrastructure.ProjectionMapper;
import ecms.infrastructure.ProjectionSql;
import ecms.infrastructure.SpringTransactionRunner;
import ecms.modules.participation.application.ParticipationEffects;
import ecms.modules.participation.application.PlanningFacts;
import ecms.modules.participation.application.ports.repositories.ParticipationStore;
import ecms.modules.participation.application.publicapi.ParticipationAccess;
import ecms.modules.participation.infrastructure.persistence.dao.JdbcParticipationRead;
import ecms.modules.participation.infrastructure.persistence.repositories.JdbcParticipationStore;
import ecms.modules.planning.application.ParticipationImpact;
import ecms.modules.planning.application.PlanningFactsService;
import ecms.modules.planning.application.ports.repositories.CatalogStore;
import ecms.modules.planning.application.ports.repositories.PlanningStore;
import ecms.modules.planning.application.publicapi.PlanningAccess;
import ecms.modules.planning.domain.policies.SchedulingPolicy;
import ecms.modules.planning.infrastructure.persistence.dao.JdbcPlanningRead;
import ecms.modules.planning.infrastructure.persistence.repositories.JdbcCatalogStore;
import ecms.modules.planning.infrastructure.persistence.repositories.JdbcPlanningStore;
import ecms.shared.BusinessFailure;
import ecms.shared.Principal;
import ecms.shared.Role;
import ecms.shared.TransactionRunner;
import java.time.*;
import java.util.*;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
@org.springframework.boot.context.properties.EnableConfigurationProperties(
    OperationalSettings.class)
public class Composition {
  @Bean
  java.util.function.Supplier<String> registrationCodes() {
    var random = new java.security.SecureRandom();
    return () -> {
      var code = new StringBuilder();
      String alphabet = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
      for (int i = 0; i < 10; i++) {
        if (i == 5) code.append('-');
        code.append(alphabet.charAt(random.nextInt(alphabet.length())));
      }
      return code.toString();
    };
  }

  @Bean
  LoginAttempts loginAttempts(OperationalSettings settings) {
    return new LoginAttempts(
        System::nanoTime,
        settings.loginWindow(),
        settings.globalLoginLimit(),
        settings.accountLoginLimit());
  }

  @Bean
  Clock clock(OperationalSettings settings) {
    return settings.fixedDemoTime() == null
        ? Clock.tickMillis(ZoneOffset.UTC)
        : Clock.fixed(settings.fixedDemoTime(), ZoneOffset.UTC);
  }

  @Bean
  TransactionRunner transactions(PlatformTransactionManager m) {
    return new SpringTransactionRunner(m);
  }

  @Bean
  ProjectionMapper projectionMapper(com.fasterxml.jackson.databind.ObjectMapper mapper) {
    return new ProjectionMapper(mapper);
  }

  @Bean
  ProjectionSql projections(JdbcTemplate j, TransactionRunner tx) {
    return new ProjectionSql(j, tx);
  }

  @Bean
  AccountStore accounts(JdbcTemplate j) {
    return new JdbcAccountStore(j);
  }

  @Bean
  IdentityAccess identity(AccountStore a) {
    return new IdentityService(a);
  }

  @Bean
  PasswordHasher passwords() {
    var encoder = new BCryptPasswordEncoder(12);
    return new PasswordHasher() {
      public String encode(String p) {
        return encoder.encode(p);
      }

      public boolean matches(String p, String h) {
        return encoder.matches(p, h);
      }
    };
  }

  @Bean
  PlanningStore planningStore(JdbcTemplate j) {
    return new JdbcPlanningStore(j);
  }

  @Bean
  CatalogStore catalogStore(JdbcTemplate j) {
    return new JdbcCatalogStore(j);
  }

  @Bean
  PlanningAccess planningAccess(PlanningStore s) {
    return new PlanningFactsService(s);
  }

  @Bean
  ParticipationStore participationStore(JdbcTemplate j) {
    return new JdbcParticipationStore(j);
  }

  @Bean
  ParticipationAccess participationAccess(ParticipationStore s) {
    return new ParticipationEffects(s);
  }

  @Bean
  ActiveReferences references(PlanningAccess p, ParticipationAccess a) {
    return id -> p.activeReferences(id) || a.activeReferences(id);
  }

  @Bean
  ecms.modules.planning.application.ActorAccess planningActors(IdentityAccess i) {
    return new ecms.modules.planning.application.ActorAccess() {
      public Role current(Principal p) {
        return i.current(p).role();
      }

      public Role lock(Principal p, List<UUID> ids) {
        var a = i.lock(p, ids);
        for (var id : ids) {
          var subject = i.subject(id);
          BusinessFailure.require(
              subject.active() && subject.role() == Role.STAFF,
              "NOT_ELIGIBLE",
              "Choose active staff.");
        }
        return a.role();
      }
    };
  }

  @Bean
  ecms.modules.participation.application.ActorAccess participationActors(IdentityAccess i) {
    return new ecms.modules.participation.application.ActorAccess() {
      public Role current(Principal p) {
        return i.current(p).role();
      }

      public Role lock(Principal p, List<UUID> ids) {
        return i.lock(p, ids).role();
      }
    };
  }

  @Bean
  PlanningFacts planningFacts(PlanningAccess p) {
    return new PlanningFacts() {
      public Event lockEvent(UUID id) {
        var e = p.lockEvent(id);
        return new Event(
            e.id(),
            e.status(),
            e.start(),
            e.end(),
            e.capacity(),
            e.open(),
            e.close(),
            e.deadline());
      }

      public Session session(UUID e, UUID id) {
        var s = p.session(e, id);
        return new Session(
            s.id(),
            s.eventId(),
            s.status(),
            s.mode(),
            s.start(),
            s.end(),
            s.capacity(),
            s.open(),
            s.close(),
            s.publicAt());
      }

      public boolean assigned(UUID e, UUID u) {
        return p.assigned(e, u);
      }
    };
  }

  @Bean
  ParticipationImpact impact(ParticipationAccess a) {
    return new ParticipationImpact() {
      public int registrations(UUID e) {
        return a.registrations(e);
      }

      public int reservations(UUID s) {
        return a.reservations(s);
      }

      public boolean history(UUID s) {
        return a.history(s);
      }

      public void cancelEvent(UUID e, Instant n) {
        a.cancelEvent(e, n);
      }

      public void cancelSession(UUID e, UUID s, boolean pub, Instant n) {
        a.cancelSession(e, s, pub, n);
      }
    };
  }

  @Bean
  SchedulingPolicy schedulingPolicy() {
    return new SchedulingPolicy();
  }

  @Bean
  JdbcIdentityRead identityRead(ProjectionMapper projections, ProjectionSql s) {
    return new JdbcIdentityRead(projections, s);
  }

  @Bean
  JdbcPlanningRead planningRead(
      ProjectionMapper projections, ProjectionSql s, TransactionRunner t, Clock clock) {
    return new JdbcPlanningRead(projections, s, t, clock);
  }

  @Bean
  JdbcParticipationRead participationRead(
      ProjectionMapper projections,
      ProjectionSql s,
      TransactionRunner t,
      Clock clock,
      ecms.modules.participation.application.ports.dao.WaitlistDao waitlists) {
    return new JdbcParticipationRead(projections, s, t, clock, waitlists);
  }
}
