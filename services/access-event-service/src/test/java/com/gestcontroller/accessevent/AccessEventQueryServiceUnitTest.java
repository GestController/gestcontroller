package com.gestcontroller.accessevent;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class AccessEventQueryServiceUnitTest {

    @Mock
    private RecentAccessDecisionRepository recentAccessDecisionRepository;

    private AccessEventQueryService queryService;

    @BeforeEach
    void setUp() {
        queryService = new AccessEventQueryService(recentAccessDecisionRepository, 20, 100);
    }

    @Test
    void returnsRecentDecisionsNewestFirst() {
        RecentAccessDecision newer = stored("evt-2", "2026-12-27T12:01:00Z");
        RecentAccessDecision older = stored("evt-1", "2026-12-27T12:00:00Z");
        when(recentAccessDecisionRepository.findAllByOrderByOccurredAtDesc(PageRequest.of(0, 20)))
                .thenReturn(List.of(newer, older));

        List<RecentAccessDecisionResponse> recent = queryService.findRecent(null);

        assertEquals(2, recent.size());
        assertEquals("evt-2", recent.get(0).eventId());
        assertEquals("evt-1", recent.get(1).eventId());
    }

    @Test
    void rejectsLimitOutsideAllowedRange() {
        assertThrows(IllegalArgumentException.class, () -> queryService.findRecent(0));
        assertThrows(IllegalArgumentException.class, () -> queryService.findRecent(101));
    }

    private RecentAccessDecision stored(String eventId, String timestamp) {
        return new RecentAccessDecision(
                eventId,
                "dec-" + eventId,
                AccessDecisionEvent.TYPE_GRANTED,
                AccessDecisionEvent.CONTRACT_VERSION,
                Instant.parse(timestamp),
                "nurse-1",
                "door-er",
                "OPEN",
                AccessDecisionEvent.DECISION_ALLOW,
                "RULE_ALLOW",
                Instant.parse(timestamp)
        );
    }
}
