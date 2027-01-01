package com.gestcontroller.accessevent;

public record RecentAccessDecisionResponse(
        String eventId,
        String decisionId,
        String type,
        int version,
        String timestamp,
        String identityId,
        String resource,
        String action,
        String decision,
        String reason
) {
    static RecentAccessDecisionResponse from(RecentAccessDecision stored) {
        return new RecentAccessDecisionResponse(
                stored.getEventId(),
                stored.getDecisionId(),
                stored.getEventType(),
                stored.getVersion(),
                stored.getOccurredAt().toString(),
                stored.getIdentityId(),
                stored.getResource(),
                stored.getAction(),
                stored.getDecision(),
                stored.getReason()
        );
    }
}
