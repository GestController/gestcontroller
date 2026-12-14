package com.gestcontroller.accesscontrol;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("unit")
class AccessControlControllerUnitTest {

    private final AccessControlController controller = new AccessControlController();

    @Test
    void healthReturnsServiceNameAndUpStatus() {
        Map<String, String> response = controller.health();

        assertEquals("access-control-service", response.get("service"));
        assertEquals("UP", response.get("status"));
    }
}
