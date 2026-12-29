package com.gestcontroller.accessevent;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Tag("integration")
@SpringBootTest
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class AccessEventServiceIntegrationTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private AccessDecisionEventConsumer accessDecisionEventConsumer;

    @Autowired
    private AccessEventQueryService accessEventQueryService;

    @Autowired
    private RecentAccessDecisionRepository recentAccessDecisionRepository;

    @BeforeEach
    void cleanStore() {
        recentAccessDecisionRepository.deleteAll();
    }

    @Test
    void contextLoadsWithControllerAndConsumerBeans() {
        assertNotNull(applicationContext.getBean(AccessEventController.class));
        assertNotNull(accessDecisionEventConsumer);
        assertNotNull(accessEventQueryService);
    }

    @Test
    void persistsConsumedDecisionAndReturnsItAsRecent() {
        RecentAccessDecisionResponse consumed = accessDecisionEventConsumer.consume(
                AccessDecisionEventConsumerUnitTest.grantedEvent("evt-int-1", "2026-12-27T12:00:00Z")
        );

        RecentAccessDecision stored = recentAccessDecisionRepository.findById("evt-int-1").orElseThrow();
        List<RecentAccessDecisionResponse> recent = accessEventQueryService.findRecent(10);

        assertEquals("ALLOW", consumed.decision());
        assertEquals("nurse-1", stored.getIdentityId());
        assertEquals(1, recent.size());
        assertEquals("evt-int-1", recent.get(0).eventId());
    }

    @Test
    void keepsSingleRowWhenSameEventIsConsumedTwice() {
        AccessDecisionEvent event = AccessDecisionEventConsumerUnitTest.grantedEvent("evt-int-2", "2026-12-27T12:05:00Z");

        accessDecisionEventConsumer.consume(event);
        accessDecisionEventConsumer.consume(event);

        assertEquals(1, recentAccessDecisionRepository.count());
    }
}
