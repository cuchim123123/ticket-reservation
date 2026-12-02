package ecms.modules.participation.application.readmodel;

public record SessionReportView(
    String mode, SessionView session, Integer capacity, CountsView counts) {}
