package com.gestcontroller.accessevent;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("unit")
class AccessEventControllerUnitTest {

    private final AccessEventController controller = new AccessEventController();

    @Test
    void healthReturnsServiceNameAndUpStatus() {
        Map<String, String> response = controller.health();

        assertEquals("access-event-service", response.get("service"));
        assertEquals("UP", response.get("status"));
    }
}
