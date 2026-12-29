package com.gestcontroller.accesscontrol;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("integration")
@SpringBootTest
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class AccessDecisionEventPublishingIntegrationTest {

    @Autowired
    private AccessDecisionService accessDecisionService;

    @Autowired
    private DecisionOutboxRepository decisionOutboxRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private PolicyEvaluationClient policyEvaluationClient;

    @MockBean
    private DecisionEventTransport decisionEventTransport;

    @Test
    void publishesGrantedEventAfterSuccessfulEvaluation() throws Exception {
        when(policyEvaluationClient.evaluate("nurse-1", "door-er", "OPEN"))
                .thenReturn(new PolicyEvaluateResponse(true, "RULE_ALLOW", 1L));

        AccessDecisionResponse response = accessDecisionService.decide(
                new AccessDecisionRequest("nurse-1", "door-er", "OPEN")
        );

        ArgumentCaptor<AccessDecisionEvent> eventCaptor = ArgumentCaptor.forClass(AccessDecisionEvent.class);
        verify(decisionEventTransport).publish(eventCaptor.capture());

        AccessDecisionEvent published = eventCaptor.getValue();
        DecisionOutboxEvent stored = decisionOutboxRepository.findAll().stream()
                .filter(event -> event.getDecisionId().equals(response.decisionId()))
                .findFirst()
                .orElseThrow();
        AccessDecisionEvent persisted = objectMapper.readValue(stored.getPayload(), AccessDecisionEvent.class);

        assertEquals("access.granted", published.type());
        assertEquals(response.decisionId(), published.decisionId());
        assertEquals("ALLOW", published.decision());
        assertEquals("RULE_ALLOW", published.reason());
        assertEquals(1, published.version());
        assertEquals(stored.getId(), published.eventId());
        assertEquals(published, persisted);
        assertNotNull(decisionOutboxRepository.findById(stored.getId()).orElseThrow().getPublishedAt());
    }

    @Test
    void publishesDeniedEventWhenPolicyIsUnavailable() {
        when(policyEvaluationClient.evaluate("nurse-2", "door-er", "OPEN"))
                .thenThrow(new IllegalStateException("policy timeout"));

        AccessDecisionResponse response = accessDecisionService.decide(
                new AccessDecisionRequest("nurse-2", "door-er", "OPEN")
        );

        ArgumentCaptor<AccessDecisionEvent> eventCaptor = ArgumentCaptor.forClass(AccessDecisionEvent.class);
        verify(decisionEventTransport).publish(eventCaptor.capture());

        DecisionOutboxEvent stored = decisionOutboxRepository.findAll().stream()
                .filter(event -> event.getDecisionId().equals(response.decisionId()))
                .findFirst()
                .orElseThrow();

        assertEquals("DENY", response.decision());
        assertEquals("access.denied", eventCaptor.getValue().type());
        assertEquals("POLICY_UNAVAILABLE", eventCaptor.getValue().reason());
        assertNotNull(stored.getPublishedAt());
    }

    @Test
    void keepsDecisionWhenTransportFails() {
        when(policyEvaluationClient.evaluate("nurse-3", "door-er", "OPEN"))
                .thenReturn(new PolicyEvaluateResponse(true, "RULE_ALLOW", 1L));
        doThrow(new IllegalStateException("broker unavailable"))
                .when(decisionEventTransport)
                .publish(any(AccessDecisionEvent.class));

        AccessDecisionResponse response = accessDecisionService.decide(
                new AccessDecisionRequest("nurse-3", "door-er", "OPEN")
        );

        DecisionOutboxEvent stored = decisionOutboxRepository.findAll().stream()
                .filter(event -> event.getDecisionId().equals(response.decisionId()))
                .findFirst()
                .orElseThrow();

        assertEquals("ALLOW", response.decision());
        assertNull(stored.getPublishedAt());
    }
}
