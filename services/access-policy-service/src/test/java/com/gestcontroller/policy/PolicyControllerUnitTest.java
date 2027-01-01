package com.gestcontroller.policy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Tag("unit")
class PolicyControllerUnitTest {

    @SuppressWarnings("unchecked")
    private final ObjectProvider<PolicyEvaluationService> provider = mock(ObjectProvider.class);

    private final PolicyController controller = new PolicyController(provider);

    private final PolicyEvaluateRequest request = new PolicyEvaluateRequest("id-1", "door-er", "OPEN");

    @Test
    void healthReturnsServiceNameAndUpStatus() {
        Map<String, String> response = controller.health();

        assertEquals("access-policy-service", response.get("service"));
        assertEquals("UP", response.get("status"));
    }

    @Test
    void evaluateReturnsServiceDecision() {
        PolicyEvaluationService service = mock(PolicyEvaluationService.class);
        PolicyEvaluateResponse expected = PolicyEvaluateResponse.of(
                PolicyDecision.ALLOW,
                new AppliedPolicy("r1", "id-1", "door-er", "OPEN", "ALLOW"),
                "RULE_ALLOW",
                1L
        );
        when(provider.getIfAvailable()).thenReturn(service);
        when(service.evaluate(request)).thenReturn(expected);

        assertEquals(expected, controller.evaluate(request));
    }

    @Test
    void evaluateReturnsUnavailableWithoutPolicyStore() {
        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> controller.evaluate(request)
        );

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
    }
}
