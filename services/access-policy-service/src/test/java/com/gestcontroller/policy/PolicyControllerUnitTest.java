package com.gestcontroller.policy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

@Tag("unit")
class PolicyControllerUnitTest {

    @Test
    void healthReturnsServiceNameAndUpStatus() {
        @SuppressWarnings("unchecked")
        ObjectProvider<PolicyEvaluationService> provider = mock(ObjectProvider.class);

        PolicyController controller = new PolicyController(provider);
        Map<String, String> response = controller.health();

        assertEquals("access-policy-service", response.get("service"));
        assertEquals("UP", response.get("status"));
    }
}
