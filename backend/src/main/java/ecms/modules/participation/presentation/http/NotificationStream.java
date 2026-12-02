package ecms.modules.participation.presentation.http;

import ecms.infrastructure.web.WebInput;
import ecms.modules.participation.application.InboxChanged;
import ecms.modules.participation.application.queries.inbox.InboxQuery;
import ecms.modules.participation.application.queries.inbox.InboxQueryHandler;
import ecms.modules.participation.application.readmodel.InboxPage;
import ecms.shared.BusinessFailure;
import ecms.shared.Principal;
import jakarta.annotation.PreDestroy;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
public class NotificationStream {
  private static final long CONNECTION_TIMEOUT_MS = 120_000;
  private static final int POLL_MS = 2_000;
  private static final int HEARTBEAT_POLLS = 8;
  private static final int CONNECTION_LIMIT = 128;
  private final InboxQueryHandler inbox;
  private final Set<Client> clients = ConcurrentHashMap.newKeySet();
  private final ExecutorService delivery =
      new ThreadPoolExecutor(4, 4, 0, TimeUnit.SECONDS, new ArrayBlockingQueue<>(CONNECTION_LIMIT));

  public NotificationStream(InboxQueryHandler inbox) {
    this.inbox = inbox;
  }

  @GetMapping(
      value = "/api/v1/me/notifications/stream",
      produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public ResponseEntity<SseEmitter> open(Authentication auth, HttpServletRequest request) {
    Principal actor = WebInput.principal(auth);
    HttpSession session = request.getSession(false);
    BusinessFailure.require(
        actor != null && session != null, "UNAUTHENTICATED", "Sign in to continue.");
    SseEmitter emitter = new SseEmitter(CONNECTION_TIMEOUT_MS);
    Client client = new Client(actor, session, emitter);
    synchronized (clients) {
      BusinessFailure.require(
          clients.size() < CONNECTION_LIMIT,
          "TEMPORARILY_UNAVAILABLE",
          "The notification stream is busy.");
      clients.add(client);
    }
    emitter.onCompletion(() -> clients.remove(client));
    emitter.onTimeout(() -> clients.remove(client));
    emitter.onError(error -> clients.remove(client));
    return ResponseEntity.ok()
        .header("X-Accel-Buffering", "no")
        .header("Cache-Control", "no-cache, no-transform")
        .body(emitter);
  }

  @TransactionalEventListener
  public void wake(InboxChanged change) {
    poll();
  }

  @Scheduled(fixedDelay = POLL_MS)
  public void poll() {
    for (Client client : clients) {
      if (!client.busy.compareAndSet(false, true)) continue;
      try {
        delivery.execute(() -> refresh(client));
      } catch (RejectedExecutionException e) {
        close(client);
      }
    }
  }

  private void refresh(Client client) {
    try {
      var session = client.session;
      int limit = session.getMaxInactiveInterval();
      if (limit > 0
          && System.currentTimeMillis() - session.getLastAccessedTime() >= limit * 1000L) {
        close(client);
        return;
      }
      var page = inbox.execute(new InboxQuery(client.actor, false, 20, null));
      if (!page.equals(client.previous)) {
        client.emitter.send(
            SseEmitter.event()
                .name(client.previous == null ? "snapshot" : "update")
                .data(page, MediaType.APPLICATION_JSON));
        client.previous = page;
        client.quiet = 0;
      } else if (++client.quiet >= HEARTBEAT_POLLS) {
        client.emitter.send(SseEmitter.event().comment("heartbeat"));
        client.quiet = 0;
      }
    } catch (IOException | IllegalStateException | BusinessFailure e) {
      close(client);
    } finally {
      client.busy.set(false);
    }
  }

  private void close(Client client) {
    if (clients.remove(client)) client.emitter.complete();
  }

  @PreDestroy
  void stop() {
    clients.forEach(this::close);
    delivery.shutdownNow();
  }

  private static final class Client {
    final Principal actor;
    final HttpSession session;
    final SseEmitter emitter;
    final AtomicBoolean busy = new AtomicBoolean();
    InboxPage previous;
    int quiet;

    Client(Principal actor, HttpSession session, SseEmitter emitter) {
      this.actor = actor;
      this.session = session;
      this.emitter = emitter;
    }
  }
}
