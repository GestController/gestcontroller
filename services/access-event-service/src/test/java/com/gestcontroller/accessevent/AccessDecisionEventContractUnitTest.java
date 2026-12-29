package com.gestcontroller.accessevent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("unit")
class AccessDecisionEventContractUnitTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void deserializesPublishedGrantedEvent() throws Exception {
        String payload = """
                {
                  "eventId": "evt-1",
                  "decisionId": "dec-1",
                  "type": "access.granted",
                  "version": 1,
                  "timestamp": "2026-12-27T12:00:00Z",
                  "identityId": "nurse-1",
                  "resource": "door-er",
                  "action": "OPEN",
                  "decision": "ALLOW",
                  "reason": "RULE_ALLOW"
                }
                """;

        AccessDecisionEvent event = objectMapper.readValue(payload, AccessDecisionEvent.class);
        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(event));

        assertEquals("evt-1", event.eventId());
        assertEquals("dec-1", event.decisionId());
        assertEquals("access.granted", event.type());
        assertEquals(1, event.version());
        assertEquals(Instant.parse("2026-12-27T12:00:00Z").toString(), event.timestamp());
        assertEquals("nurse-1", event.identityId());
        assertEquals("door-er", event.resource());
        assertEquals("OPEN", event.action());
        assertEquals("ALLOW", event.decision());
        assertEquals("RULE_ALLOW", event.reason());
        assertEquals(10, json.size());
    }
}
