package com.gestcontroller.accesscontrol;

import jakarta.validation.constraints.NotBlank;

public record AccessDecisionRequest(
        @NotBlank String identityId,
        @NotBlank String resource,
        @NotBlank String action
) {
}
