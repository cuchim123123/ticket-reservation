package ecms.bootstrap;

import ecms.identity.adapter.jdbc.*;
import ecms.identity.application.*;
import ecms.identity.application.publicapi.IdentityAccess;
import ecms.infrastructure.*;
import ecms.participation.adapter.jdbc.*;
import ecms.participation.application.*;
import ecms.participation.application.publicapi.ParticipationAccess;
import ecms.planning.adapter.jdbc.*;
import ecms.planning.application.*;
import ecms.planning.application.publicapi.PlanningAccess;
import ecms.planning.domain.SchedulingPolicy;
import ecms.shared.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class Composition {
  @Bean
  Clock clock(@Value("${ecms.demo:false}") boolean demo) {
    return demo
        ? Clock.fixed(Instant.parse("2026-12-01T03:10:00Z"), ZoneOffset.UTC)
        : Clock.tickMillis(ZoneOffset.UTC);
  }

  @Bean
  TransactionRunner transactions(PlatformTransactionManager m) {
    return new SpringTransactionRunner(m);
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
  AccountCommands accountCommands(
      AccountStore s, IdentityAccess a, ActiveReferences r, PasswordHasher h, TransactionRunner t) {
    return new AccountCommands(s, a, r, h, t);
  }

  @Bean
  ecms.planning.application.ActorAccess planningActors(IdentityAccess i) {
    return new ecms.planning.application.ActorAccess() {
      public String current(Principal p) {
        return i.current(p).role();
      }

      public String lock(Principal p, List<UUID> ids) {
        var a = i.lock(p, ids);
        for (var id : ids) {
          var subject = i.subject(id);
          BusinessFailure.require(
              subject.active() && subject.role().equals("STAFF"),
              "NOT_ELIGIBLE",
              "Choose active staff.");
        }
        return a.role();
      }
    };
  }

  @Bean
  ecms.participation.application.ActorAccess participationActors(IdentityAccess i) {
    return new ecms.participation.application.ActorAccess() {
      public String current(Principal p) {
        return i.current(p).role();
      }

      public String lock(Principal p, List<UUID> ids) {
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

      public void scheduleChanged(UUID e, UUID s, Instant n) {
        a.scheduleChanged(e, s, n);
      }
    };
  }

  @Bean
  SchedulingPolicy schedulingPolicy() {
    return new SchedulingPolicy();
  }

  @Bean
  EventCommands events(
      PlanningStore s,
      ecms.planning.application.ActorAccess a,
      ParticipationImpact i,
      TransactionRunner t,
      Clock c,
      SchedulingPolicy p) {
    return new EventCommands(s, a, i, t, c, p);
  }

  @Bean
  SessionCommands sessions(
      PlanningStore s,
      ecms.planning.application.ActorAccess a,
      ParticipationImpact i,
      TransactionRunner t,
      Clock c,
      SchedulingPolicy p) {
    return new SessionCommands(s, a, i, t, c, p);
  }

  @Bean
  CatalogCommands catalog(
      ecms.planning.application.ActorAccess a, CatalogStore s, TransactionRunner t, Clock c) {
    return new CatalogCommands(a, s, t, c);
  }

  @Bean
  RegistrationCommands registrations(
      ParticipationStore s,
      PlanningFacts p,
      ecms.participation.application.ActorAccess a,
      TransactionRunner t,
      Clock c) {
    var random = new java.security.SecureRandom();
    return new RegistrationCommands(
        s,
        p,
        a,
        t,
        c,
        () -> {
          byte[] bytes = new byte[20];
          random.nextBytes(bytes);
          String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
          StringBuilder code = new StringBuilder();
          int bits = 0, value = 0;
          for (byte b : bytes) {
            value = (value << 8) | (b & 255);
            bits += 8;
            while (bits >= 5) {
              bits -= 5;
              if (!code.isEmpty() && code.length() % 5 == 4) code.append('-');
              code.append(alphabet.charAt((value >> bits) & 31));
            }
          }
          return code.toString();
        });
  }

  @Bean
  ReservationCommands reservations(
      ParticipationStore s,
      PlanningFacts p,
      ecms.participation.application.ActorAccess a,
      TransactionRunner t,
      Clock c) {
    return new ReservationCommands(s, p, a, t, c);
  }

  @Bean
  AttendanceCommands attendance(
      ParticipationStore s,
      PlanningFacts p,
      ecms.participation.application.ActorAccess a,
      TransactionRunner t,
      Clock c) {
    return new AttendanceCommands(s, p, a, t, c);
  }

  @Bean
  PersonalCommands personal(
      ParticipationStore s,
      PlanningFacts p,
      ecms.participation.application.ActorAccess a,
      TransactionRunner t,
      Clock c) {
    return new PersonalCommands(s, p, a, t, c);
  }

  @Bean
  IdentityRead identityRead(ProjectionSql s) {
    return new JdbcIdentityRead(s);
  }

  @Bean
  PlanningRead planningRead(ProjectionSql s, TransactionRunner t, Clock clock) {
    return new JdbcPlanningRead(s, t, clock);
  }

  @Bean
  ParticipationRead participationRead(ProjectionSql s, TransactionRunner t, Clock clock) {
    return new JdbcParticipationRead(s, t, clock);
  }
}
