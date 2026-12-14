package com.gestcontroller.policy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("unit")
class PolicyControllerUnitTest {

    private final PolicyController controller = new PolicyController();

    @Test
    void healthReturnsServiceNameAndUpStatus() {
        Map<String, String> response = controller.health();

        assertEquals("access-policy-service", response.get("service"));
        assertEquals("UP", response.get("status"));
    }
}
