package com.gestcontroller.accesscontrol;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Baseline resilience check. Expand with fail-closed policy lookup (ADR-0005).
 */
@Tag("resilience")
class AccessControlResilienceTest {

    private final AccessControlController controller = new AccessControlController();

    @Test
    void healthRemainsUpWhenNoExternalDependenciesAreWired() {
        Map<String, String> response = controller.health();

        assertEquals("UP", response.get("status"));
    }
}
