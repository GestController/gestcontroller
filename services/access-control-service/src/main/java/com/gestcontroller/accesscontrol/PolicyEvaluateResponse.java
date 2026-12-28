package com.gestcontroller.accesscontrol;

public record PolicyEvaluateResponse(
        boolean allowed,
        String reasonCode,
        long policyVersion
) {
}
