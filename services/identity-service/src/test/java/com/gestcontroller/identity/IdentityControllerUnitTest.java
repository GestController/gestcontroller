package com.gestcontroller.identity;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("unit")
class IdentityControllerUnitTest {

    private final IdentityController controller = new IdentityController();

    @Test
    void healthReturnsServiceNameAndUpStatus() {
        Map<String, String> response = controller.health();

        assertEquals("identity-service", response.get("service"));
        assertEquals("UP", response.get("status"));
    }
}
