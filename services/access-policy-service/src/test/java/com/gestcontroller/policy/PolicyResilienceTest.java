package com.gestcontroller.policy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Baseline resilience check for the current scaffold.
 * Expand with policy-service-down behavior when ADR-0005 is implemented.
 */
@Tag("resilience")
class PolicyResilienceTest {

    private final PolicyController controller = new PolicyController();

    @Test
    void healthRemainsUpWhenNoExternalDependenciesAreWired() {
        Map<String, String> response = controller.health();

        assertEquals("UP", response.get("status"));
    }
}
