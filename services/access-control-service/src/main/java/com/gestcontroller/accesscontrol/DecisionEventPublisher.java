package com.gestcontroller.accesscontrol;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;

@Component
@Profile("!ci")
public class DecisionEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(DecisionEventPublisher.class);

    private final DecisionOutboxRepository decisionOutboxRepository;

    public DecisionEventPublisher(DecisionOutboxRepository decisionOutboxRepository) {
        this.decisionOutboxRepository = decisionOutboxRepository;
    }

    @Scheduled(fixedDelayString = "${gestcontroller.events.publish-interval-ms:2000}")
    @Transactional
    public void publishPending() {
        for (DecisionOutboxEvent event : decisionOutboxRepository.findByPublishedAtIsNull()) {
            log.info("Publishing decision event type={} decisionId={} payload={}",
                    event.getEventType(), event.getDecisionId(), event.getPayload());
            event.markPublished(Instant.now());
            decisionOutboxRepository.save(event);
        }
    }
}
