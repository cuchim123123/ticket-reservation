package ecms.participation.application.commands.readnotification;

import static ecms.shared.BusinessFailure.*;

import ecms.participation.application.ActorAccess;
import ecms.participation.application.ports.repositories.PersonalRepository;
import ecms.shared.Role;
import ecms.shared.TransactionRunner;
import java.time.Clock;
import java.util.UUID;

public final class ReadNotificationHandler {
  private final PersonalRepository personalRecords;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;

  public ReadNotificationHandler(
      PersonalRepository personalRecords, ActorAccess actors, TransactionRunner tx, Clock clock) {
    this.personalRecords = personalRecords;
    this.actors = actors;
    this.tx = tx;
    this.clock = clock;
  }

  public UUID execute(ReadNotificationCommand input) {
    return tx.required(
        () -> {
          actors.requireRole(input.actor(), Role.ATTENDEE);
          return personalRecords.readNotice(input.id(), input.actor().id(), clock.instant());
        });
  }
}
