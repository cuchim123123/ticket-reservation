package ecms.participation.application.ports.repositories;

public interface ParticipationStore
    extends RegistrationRepository,
        ReservationRepository,
        AttendanceRepository,
        PersonalRepository,
        ParticipationLifecycleRepository {}
