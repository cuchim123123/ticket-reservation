package ecms.modules.identity.application;

public interface PasswordHasher {
  String encode(String password);

  boolean matches(String password, String hash);
}
