package com.gestcontroller.accesscontrol;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class AccessDecisionEventContractUnitTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void serializesGrantedEventWithRequiredContractFields() throws Exception {
        AccessDecisionEvent event = new AccessDecisionEvent(
                "evt-1",
                "dec-1",
                "access.granted",
                AccessDecisionEvent.CONTRACT_VERSION,
                Instant.parse("2026-12-27T12:00:00Z").toString(),
                "nurse-1",
                "door-er",
                "OPEN",
                "ALLOW",
                "RULE_ALLOW"
        );

        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(event));

        assertEquals("evt-1", json.get("eventId").asText());
        assertEquals("dec-1", json.get("decisionId").asText());
        assertEquals("access.granted", json.get("type").asText());
        assertEquals(1, json.get("version").asInt());
        assertEquals("2026-12-27T12:00:00Z", json.get("timestamp").asText());
        assertEquals("nurse-1", json.get("identityId").asText());
        assertEquals("door-er", json.get("resource").asText());
        assertEquals("OPEN", json.get("action").asText());
        assertEquals("ALLOW", json.get("decision").asText());
        assertEquals("RULE_ALLOW", json.get("reason").asText());
        assertEquals(10, json.size());
    }

    @Test
    void serializesDeniedEventType() throws Exception {
        AccessDecisionEvent event = new AccessDecisionEvent(
                "evt-2",
                "dec-2",
                "access.denied",
                AccessDecisionEvent.CONTRACT_VERSION,
                Instant.parse("2026-12-27T12:00:00Z").toString(),
                "nurse-1",
                "door-er",
                "OPEN",
                "DENY",
                "POLICY_UNAVAILABLE"
        );

        AccessDecisionEvent restored = objectMapper.readValue(
                objectMapper.writeValueAsString(event),
                AccessDecisionEvent.class
        );

        assertEquals("access.denied", restored.type());
        assertEquals("DENY", restored.decision());
        assertEquals("POLICY_UNAVAILABLE", restored.reason());
        assertTrue(restored.version() == AccessDecisionEvent.CONTRACT_VERSION);
    }
}
