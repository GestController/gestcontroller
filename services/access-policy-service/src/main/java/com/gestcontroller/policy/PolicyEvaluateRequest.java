package com.gestcontroller.policy;

import jakarta.validation.constraints.NotBlank;

public record PolicyEvaluateRequest(
        @NotBlank String identityId,
        @NotBlank String resource,
        @NotBlank String action
) {
}
