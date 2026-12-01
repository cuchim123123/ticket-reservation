package ecms.participation.application.readmodel;

public record CountsView(Integer confirmed, Integer cancelled, Integer checkedIn, Double rate) {}
