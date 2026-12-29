package com.gestcontroller.accessevent;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataAccessResourceFailureException;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("resilience")
@ExtendWith(MockitoExtension.class)
class AccessEventResilienceTest {

    @Mock
    private RecentAccessDecisionRepository recentAccessDecisionRepository;

    private AccessDecisionEventConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new AccessDecisionEventConsumer(recentAccessDecisionRepository, 80, 3, 0);
    }

    @AfterEach
    void tearDown() {
        consumer.shutdown();
    }

    @Test
    void healthRemainsUpWhenEventStoreIsUnavailable() {
        @SuppressWarnings("unchecked")
        ObjectProvider<AccessDecisionEventConsumer> consumerProvider = mock(ObjectProvider.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<AccessEventQueryService> queryProvider = mock(ObjectProvider.class);

        AccessEventController controller = new AccessEventController(consumerProvider, queryProvider);
        Map<String, String> response = controller.health();

        assertEquals("UP", response.get("status"));
    }

    @Test
    void retriesPersistenceUntilSaveSucceeds() {
        AccessDecisionEvent event = AccessDecisionEventConsumerUnitTest.grantedEvent("evt-retry", "2026-12-27T12:00:00Z");
        AtomicInteger attempts = new AtomicInteger();
        when(recentAccessDecisionRepository.findById("evt-retry")).thenReturn(Optional.empty());
        when(recentAccessDecisionRepository.save(any(RecentAccessDecision.class))).thenAnswer(invocation -> {
            if (attempts.incrementAndGet() < 3) {
                throw new DataAccessResourceFailureException("temporary write failure");
            }
            return invocation.getArgument(0);
        });

        RecentAccessDecisionResponse response = consumer.consume(event);

        assertEquals("evt-retry", response.eventId());
        assertEquals(3, attempts.get());
        verify(recentAccessDecisionRepository, times(3)).save(any(RecentAccessDecision.class));
    }

    @Test
    void failsWhenPersistenceKeepsFailing() {
        AccessDecisionEvent event = AccessDecisionEventConsumerUnitTest.grantedEvent("evt-fail", "2026-12-27T12:00:00Z");
        when(recentAccessDecisionRepository.findById("evt-fail")).thenReturn(Optional.empty());
        when(recentAccessDecisionRepository.save(any(RecentAccessDecision.class)))
                .thenThrow(new DataAccessResourceFailureException("database unavailable"));

        PersistenceFailedException error = assertThrows(
                PersistenceFailedException.class,
                () -> consumer.consume(event)
        );

        assertEquals("Failed to persist decision event evt-fail after 3 attempts", error.getMessage());
        verify(recentAccessDecisionRepository, times(3)).save(any(RecentAccessDecision.class));
    }

    @Test
    void failsWhenPersistenceTimesOut() {
        AccessDecisionEvent event = AccessDecisionEventConsumerUnitTest.grantedEvent("evt-timeout", "2026-12-27T12:00:00Z");
        when(recentAccessDecisionRepository.findById("evt-timeout")).thenAnswer(invocation -> {
            Thread.sleep(250);
            return Optional.empty();
        });

        PersistenceFailedException error = assertThrows(
                PersistenceFailedException.class,
                () -> consumer.consume(event)
        );

        assertEquals("Failed to persist decision event evt-timeout after 3 attempts", error.getMessage());
    }
}
