package com.gestcontroller.policy;

/**
 * Result of a policy evaluation. {@code appliedPolicy} is null when no rule matched.
 * {@code allowed}, {@code reasonCode} and {@code policyVersion} are read by access-control-service.
 */
public record PolicyEvaluateResponse(
        PolicyDecision decision,
        AppliedPolicy appliedPolicy,
        boolean allowed,
        String reasonCode,
        long policyVersion
) {

    static PolicyEvaluateResponse of(
            PolicyDecision decision,
            AppliedPolicy appliedPolicy,
            String reasonCode,
            long policyVersion
    ) {
        return new PolicyEvaluateResponse(
                decision,
                appliedPolicy,
                decision == PolicyDecision.ALLOW,
                reasonCode,
                policyVersion
        );
    }
}
