package com.gestcontroller.accessevent;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * JSON contract for access decision events published by access-control-service.
 * Types: {@code access.granted} and {@code access.denied}. Version 1.
 */
public record AccessDecisionEvent(
        @NotBlank String eventId,
        @NotBlank String decisionId,
        @NotBlank String type,
        @NotNull @Min(1) Integer version,
        @NotBlank String timestamp,
        @NotBlank String identityId,
        @NotBlank String resource,
        @NotBlank String action,
        @NotBlank String decision,
        @NotBlank String reason
) {
    public static final int CONTRACT_VERSION = 1;
    public static final String TYPE_GRANTED = "access.granted";
    public static final String TYPE_DENIED = "access.denied";
    public static final String DECISION_ALLOW = "ALLOW";
    public static final String DECISION_DENY = "DENY";
}
