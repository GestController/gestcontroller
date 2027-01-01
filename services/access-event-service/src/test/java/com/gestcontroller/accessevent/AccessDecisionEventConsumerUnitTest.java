package com.gestcontroller.accessevent;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class AccessDecisionEventConsumerUnitTest {

    @Mock
    private RecentAccessDecisionRepository recentAccessDecisionRepository;

    private AccessDecisionEventConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new AccessDecisionEventConsumer(recentAccessDecisionRepository, 500, 3, 0);
    }

    @AfterEach
    void tearDown() {
        consumer.shutdown();
    }

    @Test
    void persistsGrantedDecisionEvent() {
        AccessDecisionEvent event = grantedEvent("evt-1", "2026-12-27T12:00:00Z");
        when(recentAccessDecisionRepository.findById("evt-1")).thenReturn(Optional.empty());
        when(recentAccessDecisionRepository.save(any(RecentAccessDecision.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RecentAccessDecisionResponse response = consumer.consume(event);

        assertEquals("evt-1", response.eventId());
        assertEquals("access.granted", response.type());
        assertEquals("ALLOW", response.decision());
        verify(recentAccessDecisionRepository).save(any(RecentAccessDecision.class));
    }

    @Test
    void ignoresDuplicateEventId() {
        AccessDecisionEvent event = grantedEvent("evt-dup", "2026-12-27T12:00:00Z");
        RecentAccessDecision stored = storedDecision("evt-dup");
        when(recentAccessDecisionRepository.findById("evt-dup")).thenReturn(Optional.of(stored));

        RecentAccessDecisionResponse response = consumer.consume(event);

        assertEquals("evt-dup", response.eventId());
        verify(recentAccessDecisionRepository, never()).save(any(RecentAccessDecision.class));
    }

    @Test
    void rejectsUnsupportedEventType() {
        AccessDecisionEvent event = new AccessDecisionEvent(
                "evt-bad",
                "dec-1",
                "door.opened",
                1,
                "2026-12-27T12:00:00Z",
                "nurse-1",
                "door-er",
                "OPEN",
                "ALLOW",
                "RULE_ALLOW"
        );

        assertThrows(IllegalArgumentException.class, () -> consumer.consume(event));
        verify(recentAccessDecisionRepository, never()).save(any(RecentAccessDecision.class));
    }

    static AccessDecisionEvent grantedEvent(String eventId, String timestamp) {
        return new AccessDecisionEvent(
                eventId,
                "dec-" + eventId,
                AccessDecisionEvent.TYPE_GRANTED,
                AccessDecisionEvent.CONTRACT_VERSION,
                timestamp,
                "nurse-1",
                "door-er",
                "OPEN",
                AccessDecisionEvent.DECISION_ALLOW,
                "RULE_ALLOW"
        );
    }

    static RecentAccessDecision storedDecision(String eventId) {
        return new RecentAccessDecision(
                eventId,
                "dec-" + eventId,
                AccessDecisionEvent.TYPE_GRANTED,
                AccessDecisionEvent.CONTRACT_VERSION,
                Instant.parse("2026-12-27T12:00:00Z"),
                "nurse-1",
                "door-er",
                "OPEN",
                AccessDecisionEvent.DECISION_ALLOW,
                "RULE_ALLOW",
                Instant.parse("2026-12-27T12:00:01Z")
        );
    }
}
