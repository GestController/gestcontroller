package com.gestcontroller.accesscontrol;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class AccessDecisionServiceUnitTest {

    @Mock
    private PolicyEvaluationClient policyEvaluationClient;

    @Mock
    private AccessDecisionRepository accessDecisionRepository;

    @Mock
    private DecisionOutboxRepository decisionOutboxRepository;

    private AccessDecisionService accessDecisionService;

    @BeforeEach
    void setUp() {
        accessDecisionService = new AccessDecisionService(
                policyEvaluationClient,
                accessDecisionRepository,
                decisionOutboxRepository,
                new ObjectMapper(),
                5_000
        );
        when(accessDecisionRepository.save(any(AccessDecision.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(decisionOutboxRepository.save(any(DecisionOutboxEvent.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void allowsWhenPolicyAllows() {
        when(policyEvaluationClient.evaluate("nurse-1", "door-er", "OPEN"))
                .thenReturn(new PolicyEvaluateResponse(true, "RULE_ALLOW", 1L));

        AccessDecisionResponse response = accessDecisionService.decide(
                new AccessDecisionRequest("nurse-1", "door-er", "OPEN")
        );

        assertEquals("ALLOW", response.decision());
        assertEquals("RULE_ALLOW", response.reason());
        assertEquals("access.granted", response.eventType());
    }

    @Test
    void deniesWhenPolicyDenies() {
        when(policyEvaluationClient.evaluate("nurse-1", "door-er", "OPEN"))
                .thenReturn(new PolicyEvaluateResponse(false, "NO_MATCHING_RULE", 1L));

        AccessDecisionResponse response = accessDecisionService.decide(
                new AccessDecisionRequest("nurse-1", "door-er", "OPEN")
        );

        assertEquals("DENY", response.decision());
        assertEquals("NO_MATCHING_RULE", response.reason());
        assertEquals("access.denied", response.eventType());
    }

    @Test
    void persistsDecisionAndOutboxEvent() {
        when(policyEvaluationClient.evaluate("nurse-1", "door-er", "OPEN"))
                .thenReturn(new PolicyEvaluateResponse(true, "RULE_ALLOW", 1L));

        accessDecisionService.decide(new AccessDecisionRequest("nurse-1", "door-er", "OPEN"));

        ArgumentCaptor<AccessDecision> decisionCaptor = ArgumentCaptor.forClass(AccessDecision.class);
        ArgumentCaptor<DecisionOutboxEvent> outboxCaptor = ArgumentCaptor.forClass(DecisionOutboxEvent.class);
        verify(accessDecisionRepository).save(decisionCaptor.capture());
        verify(decisionOutboxRepository).save(outboxCaptor.capture());

        assertEquals("ALLOW", decisionCaptor.getValue().getDecision());
        assertEquals("access.granted", outboxCaptor.getValue().getEventType());
    }
}
