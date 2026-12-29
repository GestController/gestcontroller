package com.gestcontroller.accesscontrol;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "gestcontroller.events.broker", havingValue = "log", matchIfMissing = true)
public class LoggingDecisionEventTransport implements DecisionEventTransport {

    private static final Logger log = LoggerFactory.getLogger(LoggingDecisionEventTransport.class);

    private final ObjectMapper objectMapper;

    public LoggingDecisionEventTransport(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void publish(AccessDecisionEvent event) {
        try {
            log.info("Published decision event broker=log type={} eventId={} decisionId={} payload={}",
                    event.type(), event.eventId(), event.decisionId(), objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Unable to serialize decision event " + event.eventId(), ex);
        }
    }
}
