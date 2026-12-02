package ecms.modules.participation.application.ports.repositories;

public interface ParticipationStore
    extends RegistrationRepository,
        ReservationRepository,
        AttendanceRepository,
        ParticipationLifecycleRepository {}
