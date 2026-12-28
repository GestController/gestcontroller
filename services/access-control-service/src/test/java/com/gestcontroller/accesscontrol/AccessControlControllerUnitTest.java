package com.gestcontroller.accesscontrol;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

@Tag("unit")
class AccessControlControllerUnitTest {

    @Test
    void healthReturnsServiceNameAndUpStatus() {
        @SuppressWarnings("unchecked")
        ObjectProvider<AccessDecisionService> provider = mock(ObjectProvider.class);

        AccessControlController controller = new AccessControlController(provider);
        Map<String, String> response = controller.health();

        assertEquals("access-control-service", response.get("service"));
        assertEquals("UP", response.get("status"));
    }
}
