package com.gestcontroller.accesscontrol;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DecisionEventPublisherUnitTest {

    @Mock
    private DecisionOutboxRepository decisionOutboxRepository;

    @Mock
    private DecisionEventTransport decisionEventTransport;

    private DecisionEventPublisher decisionEventPublisher;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        decisionEventPublisher = new DecisionEventPublisher(
                decisionOutboxRepository,
                decisionEventTransport,
                objectMapper
        );
    }

    @Test
    void publishesPendingEventAndMarksItPublished() throws Exception {
        DecisionOutboxEvent outboxEvent = pendingEvent("evt-1", "dec-1", "access.granted", "ALLOW", "RULE_ALLOW");
        when(decisionOutboxRepository.findByPublishedAtIsNull()).thenReturn(List.of(outboxEvent));
        when(decisionOutboxRepository.save(any(DecisionOutboxEvent.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        decisionEventPublisher.publishPending();

        ArgumentCaptor<AccessDecisionEvent> eventCaptor = ArgumentCaptor.forClass(AccessDecisionEvent.class);
        verify(decisionEventTransport).publish(eventCaptor.capture());
        verify(decisionOutboxRepository).save(outboxEvent);

        assertEquals("evt-1", eventCaptor.getValue().eventId());
        assertEquals("access.granted", eventCaptor.getValue().type());
        assertEquals("ALLOW", eventCaptor.getValue().decision());
        assertNotNull(outboxEvent.getPublishedAt());
    }

    @Test
    void leavesEventUnpublishedWhenTransportFails() throws Exception {
        DecisionOutboxEvent outboxEvent = pendingEvent("evt-2", "dec-2", "access.denied", "DENY", "NO_MATCHING_RULE");
        when(decisionOutboxRepository.findById("evt-2")).thenReturn(Optional.of(outboxEvent));
        doThrow(new IllegalStateException("broker unavailable"))
                .when(decisionEventTransport)
                .publish(any(AccessDecisionEvent.class));

        decisionEventPublisher.publish("evt-2");

        verify(decisionOutboxRepository, never()).save(any(DecisionOutboxEvent.class));
        assertNull(outboxEvent.getPublishedAt());
    }

    private DecisionOutboxEvent pendingEvent(
            String eventId,
            String decisionId,
            String type,
            String decision,
            String reason
    ) throws Exception {
        AccessDecisionEvent payload = new AccessDecisionEvent(
                eventId,
                decisionId,
                type,
                AccessDecisionEvent.CONTRACT_VERSION,
                Instant.parse("2026-12-27T12:00:00Z").toString(),
                "nurse-1",
                "door-er",
                "OPEN",
                decision,
                reason
        );
        return new DecisionOutboxEvent(
                eventId,
                decisionId,
                type,
                objectMapper.writeValueAsString(payload),
                Instant.parse("2026-12-27T12:00:00Z")
        );
    }
}
