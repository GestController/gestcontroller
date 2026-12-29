package com.gestcontroller.accessevent;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

@Tag("unit")
class AccessEventControllerUnitTest {

    @Test
    void healthReturnsServiceNameAndUpStatus() {
        @SuppressWarnings("unchecked")
        ObjectProvider<AccessDecisionEventConsumer> consumerProvider = mock(ObjectProvider.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<AccessEventQueryService> queryProvider = mock(ObjectProvider.class);

        AccessEventController controller = new AccessEventController(consumerProvider, queryProvider);
        Map<String, String> response = controller.health();

        assertEquals("access-event-service", response.get("service"));
        assertEquals("UP", response.get("status"));
    }
}
