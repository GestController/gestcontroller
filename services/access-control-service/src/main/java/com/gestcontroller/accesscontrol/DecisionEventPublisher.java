package com.gestcontroller.accesscontrol;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
@Profile("!ci")
public class DecisionEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(DecisionEventPublisher.class);

    private final DecisionOutboxRepository decisionOutboxRepository;
    private final DecisionEventTransport decisionEventTransport;
    private final ObjectMapper objectMapper;

    public DecisionEventPublisher(
            DecisionOutboxRepository decisionOutboxRepository,
            DecisionEventTransport decisionEventTransport,
            ObjectMapper objectMapper
    ) {
        this.decisionOutboxRepository = decisionOutboxRepository;
        this.decisionEventTransport = decisionEventTransport;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedDelayString = "${gestcontroller.events.publish-interval-ms:2000}")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public synchronized void publishPending() {
        for (DecisionOutboxEvent event : decisionOutboxRepository.findByPublishedAtIsNull()) {
            publish(event);
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public synchronized void publish(String outboxEventId) {
        decisionOutboxRepository.findById(outboxEventId).ifPresent(this::publish);
    }

    private void publish(DecisionOutboxEvent event) {
        if (event.getPublishedAt() != null) {
            return;
        }
        try {
            AccessDecisionEvent payload = objectMapper.readValue(event.getPayload(), AccessDecisionEvent.class);
            decisionEventTransport.publish(payload);
            event.markPublished(Instant.now());
            decisionOutboxRepository.save(event);
        } catch (JsonProcessingException | RuntimeException ex) {
            log.error("Failed to publish decision event outboxId={} decisionId={} type={}",
                    event.getId(), event.getDecisionId(), event.getEventType(), ex);
        }
    }
}
