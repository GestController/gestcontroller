package com.gestcontroller.policy;

public record AppliedPolicy(
        String id,
        String identityId,
        String resource,
        String action,
        String effect
) {

    static AppliedPolicy from(PolicyRule rule) {
        return new AppliedPolicy(
                rule.getId(),
                rule.getIdentityId(),
                rule.getResource(),
                rule.getAction(),
                rule.getEffect()
        );
    }
}
