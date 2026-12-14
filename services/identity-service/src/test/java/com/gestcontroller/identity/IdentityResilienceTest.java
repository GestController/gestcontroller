package com.gestcontroller.identity;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Baseline resilience check for the current scaffold.
 * Expand with circuit-breaker / fail-open cases when ADR-0005 is implemented.
 */
@Tag("resilience")
class IdentityResilienceTest {

    private final IdentityController controller = new IdentityController();

    @Test
    void healthRemainsUpWhenNoExternalDependenciesAreWired() {
        Map<String, String> response = controller.health();

        assertEquals("UP", response.get("status"));
    }
}
