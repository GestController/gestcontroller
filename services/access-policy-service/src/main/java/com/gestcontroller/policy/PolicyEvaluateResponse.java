package com.gestcontroller.policy;

public record PolicyEvaluateResponse(
        boolean allowed,
        String reasonCode,
        long policyVersion
) {
}
