package ecms.modules.participation.application.commands.marknoticesread;

import ecms.modules.participation.application.ActorAccess;
import ecms.modules.participation.application.ports.repositories.InboxRepository;
import ecms.shared.*;
import java.time.*;
import java.util.*;

public final class MarkNoticesReadHandler {
  private final InboxRepository repository;
  private final ActorAccess actors;
  private final TransactionRunner tx;
  private final Clock clock;

  public MarkNoticesReadHandler(
      InboxRepository repository, ActorAccess actors, TransactionRunner tx, Clock clock) {
    this.repository = repository;
    this.actors = actors;
    this.tx = tx;
    this.clock = clock;
  }

  public void execute(MarkNoticesReadCommand input) {
    tx.required(
        () -> {
          actors.lock(input.actor(), List.of());
          repository.markRead(input.actor().id(), input.ids(), clock.instant());
          return null;
        });
  }
}
