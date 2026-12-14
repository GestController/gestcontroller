package com.gestcontroller.accessevent;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Baseline resilience check. Expand with idempotent consumers and DLQ reprocessing.
 */
@Tag("resilience")
class AccessEventResilienceTest {

    private final AccessEventController controller = new AccessEventController();

    @Test
    void healthRemainsUpWhenNoExternalDependenciesAreWired() {
        Map<String, String> response = controller.health();

        assertEquals("UP", response.get("status"));
    }
}
