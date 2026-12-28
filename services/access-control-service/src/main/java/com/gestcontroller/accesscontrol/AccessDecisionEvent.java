package com.gestcontroller.accesscontrol;

/**
 * JSON contract for access decision events published after each evaluation.
 * Types: {@code access.granted} and {@code access.denied}. Version 1.
 */
public record AccessDecisionEvent(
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
    public static final int CONTRACT_VERSION = 1;
}
