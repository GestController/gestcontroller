package com.gestcontroller.accesscontrol;

public record AccessDecisionResponse(
        String decisionId,
        String identityId,
        String resource,
        String action,
        String decision,
        String reason,
        String eventType
) {
}
