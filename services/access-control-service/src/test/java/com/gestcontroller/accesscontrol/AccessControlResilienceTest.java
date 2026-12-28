package com.gestcontroller.accesscontrol;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Tag("resilience")
@ExtendWith(MockitoExtension.class)
class AccessControlResilienceTest {

    @Mock
    private PolicyEvaluationClient policyEvaluationClient;

    @Mock
    private AccessDecisionRepository accessDecisionRepository;

    @Mock
    private DecisionOutboxRepository decisionOutboxRepository;

    @Mock
    private DecisionEventPublisher decisionEventPublisher;

    private AccessDecisionService accessDecisionService;

    @BeforeEach
    void setUp() {
        accessDecisionService = new AccessDecisionService(
                policyEvaluationClient,
                accessDecisionRepository,
                decisionOutboxRepository,
                decisionEventPublisher,
                new ObjectMapper(),
                5_000
        );
    }

    @Test
    void healthRemainsUpWhenDecisionStoreIsUnavailable() {
        @SuppressWarnings("unchecked")
        ObjectProvider<AccessDecisionService> provider = mock(ObjectProvider.class);

        AccessControlController controller = new AccessControlController(provider);
        Map<String, String> response = controller.health();

        assertEquals("UP", response.get("status"));
    }

    @Test
    void deniesWhenPolicyServiceThrows() {
        when(accessDecisionRepository.save(any(AccessDecision.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(decisionOutboxRepository.save(any(DecisionOutboxEvent.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(policyEvaluationClient.evaluate("nurse-1", "door-er", "OPEN"))
                .thenThrow(new IllegalStateException("policy timeout"));

        AccessDecisionResponse response = accessDecisionService.decide(
                new AccessDecisionRequest("nurse-1", "door-er", "OPEN")
        );

        assertEquals("DENY", response.decision());
        assertEquals("POLICY_UNAVAILABLE", response.reason());
        assertEquals("access.denied", response.eventType());
    }

    @Test
    void deniesWhenPolicyResponseIsUnclear() {
        when(accessDecisionRepository.save(any(AccessDecision.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(decisionOutboxRepository.save(any(DecisionOutboxEvent.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(policyEvaluationClient.evaluate("nurse-1", "door-er", "OPEN"))
                .thenReturn(new PolicyEvaluateResponse(true, " ", 1L));

        AccessDecisionResponse response = accessDecisionService.decide(
                new AccessDecisionRequest("nurse-1", "door-er", "OPEN")
        );

        assertEquals("DENY", response.decision());
        assertEquals("POLICY_UNAVAILABLE", response.reason());
    }
}
