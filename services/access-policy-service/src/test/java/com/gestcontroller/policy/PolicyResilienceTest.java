package com.gestcontroller.policy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

@Tag("resilience")
class PolicyResilienceTest {

    @Test
    void healthRemainsUpWhenPolicyStoreIsUnavailable() {
        @SuppressWarnings("unchecked")
        ObjectProvider<PolicyEvaluationService> provider = mock(ObjectProvider.class);

        PolicyController controller = new PolicyController(provider);
        Map<String, String> response = controller.health();

        assertEquals("UP", response.get("status"));
    }
}
