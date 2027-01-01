package com.gestcontroller.accessevent;

import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
@Profile("!ci")
public class AccessDecisionEventConsumer {

    private final RecentAccessDecisionRepository recentAccessDecisionRepository;
    private final long persistTimeoutMs;
    private final int persistMaxAttempts;
    private final long persistRetryBackoffMs;
    private final ExecutorService executor;

    public AccessDecisionEventConsumer(
            RecentAccessDecisionRepository recentAccessDecisionRepository,
            @Value("${gestcontroller.events.persist-timeout-ms:2000}") long persistTimeoutMs,
            @Value("${gestcontroller.events.persist-max-attempts:3}") int persistMaxAttempts,
            @Value("${gestcontroller.events.persist-retry-backoff-ms:50}") long persistRetryBackoffMs
    ) {
        this.recentAccessDecisionRepository = recentAccessDecisionRepository;
        this.persistTimeoutMs = persistTimeoutMs;
        this.persistMaxAttempts = persistMaxAttempts;
        this.persistRetryBackoffMs = persistRetryBackoffMs;
        this.executor = Executors.newCachedThreadPool();
    }

    public RecentAccessDecisionResponse consume(AccessDecisionEvent event) {
        validate(event);
        RuntimeException lastFailure = null;
        for (int attempt = 1; attempt <= persistMaxAttempts; attempt++) {
            try {
                return persistOnce(event);
            } catch (RuntimeException ex) {
                lastFailure = ex;
                if (attempt == persistMaxAttempts) {
                    break;
                }
                sleepBackoff();
            }
        }
        throw new PersistenceFailedException(
                "Failed to persist decision event " + event.eventId() + " after " + persistMaxAttempts + " attempts",
                lastFailure
        );
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }

    private RecentAccessDecisionResponse persistOnce(AccessDecisionEvent event) {
        Future<RecentAccessDecisionResponse> future = executor.submit(() -> persist(event));
        try {
            return future.get(persistTimeoutMs, TimeUnit.MILLISECONDS);
        } catch (TimeoutException ex) {
            future.cancel(true);
            throw new PersistenceFailedException("Timed out persisting decision event " + event.eventId(), ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            future.cancel(true);
            throw new PersistenceFailedException("Interrupted while persisting decision event " + event.eventId(), ex);
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause() == null ? ex : ex.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new PersistenceFailedException("Failed to persist decision event " + event.eventId(), cause);
        }
    }

    private RecentAccessDecisionResponse persist(AccessDecisionEvent event) {
        Optional<RecentAccessDecision> existing = recentAccessDecisionRepository.findById(event.eventId());
        if (existing.isPresent()) {
            return RecentAccessDecisionResponse.from(existing.get());
        }

        RecentAccessDecision stored = recentAccessDecisionRepository.save(new RecentAccessDecision(
                event.eventId(),
                event.decisionId(),
                event.type(),
                event.version(),
                Instant.parse(event.timestamp()),
                event.identityId(),
                event.resource(),
                event.action(),
                event.decision(),
                event.reason(),
                Instant.now()
        ));
        return RecentAccessDecisionResponse.from(stored);
    }

    private void validate(AccessDecisionEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("Decision event is required");
        }
        if (event.version() == null || event.version() != AccessDecisionEvent.CONTRACT_VERSION) {
            throw new IllegalArgumentException("Unsupported decision event version");
        }
        if (!AccessDecisionEvent.TYPE_GRANTED.equals(event.type())
                && !AccessDecisionEvent.TYPE_DENIED.equals(event.type())) {
            throw new IllegalArgumentException("Unsupported decision event type");
        }
        if (!AccessDecisionEvent.DECISION_ALLOW.equals(event.decision())
                && !AccessDecisionEvent.DECISION_DENY.equals(event.decision())) {
            throw new IllegalArgumentException("Unsupported decision value");
        }
        if (AccessDecisionEvent.TYPE_GRANTED.equals(event.type())
                && !AccessDecisionEvent.DECISION_ALLOW.equals(event.decision())) {
            throw new IllegalArgumentException("Granted events must carry ALLOW");
        }
        if (AccessDecisionEvent.TYPE_DENIED.equals(event.type())
                && !AccessDecisionEvent.DECISION_DENY.equals(event.decision())) {
            throw new IllegalArgumentException("Denied events must carry DENY");
        }
        try {
            Instant.parse(event.timestamp());
        } catch (DateTimeParseException | NullPointerException ex) {
            throw new IllegalArgumentException("Invalid decision event timestamp", ex);
        }
    }

    private void sleepBackoff() {
        if (persistRetryBackoffMs <= 0) {
            return;
        }
        try {
            Thread.sleep(persistRetryBackoffMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new PersistenceFailedException("Interrupted while retrying decision event persistence", ex);
        }
    }
}
