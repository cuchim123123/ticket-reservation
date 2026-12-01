package ecms.bootstrap;

import ecms.identity.application.ActiveReferences;
import ecms.identity.application.LoginAttempts;
import ecms.identity.application.PasswordHasher;
import ecms.identity.application.commands.createaccount.CreateAccountHandler;
import ecms.identity.application.commands.login.LoginHandler;
import ecms.identity.application.commands.updateaccount.UpdateAccountHandler;
import ecms.identity.application.commands.updateprofile.UpdateProfileHandler;
import ecms.identity.application.ports.repositories.AccountStore;
import ecms.identity.application.publicapi.IdentityAccess;
import ecms.identity.application.queries.currentuser.CurrentUserQueryHandler;
import ecms.identity.application.queries.getuser.GetUserQueryHandler;
import ecms.identity.application.queries.listusers.ListUsersQueryHandler;
import ecms.shared.TransactionRunner;
import java.time.*;
import java.util.*;
import org.springframework.context.annotation.*;

@Configuration(proxyBeanMethods = false)
class IdentityUseCases {
  @Bean
  LoginHandler loginHandler(AccountStore store, PasswordHasher hasher, LoginAttempts attempts) {
    return new LoginHandler(store, hasher, attempts);
  }

  @Bean
  CreateAccountHandler createAccountHandler(
      AccountStore store, IdentityAccess identity, PasswordHasher hasher, TransactionRunner tx) {
    return new CreateAccountHandler(store, identity, hasher, tx);
  }

  @Bean
  UpdateAccountHandler updateAccountHandler(
      AccountStore store,
      IdentityAccess identity,
      ActiveReferences references,
      TransactionRunner tx) {
    return new UpdateAccountHandler(store, identity, references, tx);
  }

  @Bean
  CurrentUserQueryHandler currentUserQueryHandler(ecms.identity.application.ports.dao.UserDao dao) {
    return new CurrentUserQueryHandler(dao);
  }

  @Bean
  ListUsersQueryHandler listUsersQueryHandler(ecms.identity.application.ports.dao.UserDao dao) {
    return new ListUsersQueryHandler(dao);
  }

  @Bean
  GetUserQueryHandler getUserQueryHandler(ecms.identity.application.ports.dao.UserDao dao) {
    return new GetUserQueryHandler(dao);
  }

  @Bean
  UpdateProfileHandler updateProfileHandler(
      AccountStore accounts,
      IdentityAccess identity,
      PasswordHasher passwords,
      LoginAttempts attempts,
      TransactionRunner tx) {
    return new UpdateProfileHandler(accounts, identity, passwords, attempts, tx);
  }
}
