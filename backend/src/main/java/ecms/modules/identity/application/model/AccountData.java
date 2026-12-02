package ecms.modules.identity.application.model;

public record AccountData(
    String email, String displayName, String role, boolean active, String password) {}
