package com.gestcontroller.policy;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.Comparator;

@Service
@Profile("!ci")
public class PolicyEvaluationService {

    static final long POLICY_VERSION = 1L;

    // Deny wins over allow when several rules match; the id keeps the choice stable.
    private static final Comparator<PolicyRule> PRECEDENCE = Comparator
            .comparing(PolicyEvaluationService::allows)
            .thenComparing(PolicyRule::getId);

    private final PolicyRuleRepository policyRuleRepository;

    public PolicyEvaluationService(PolicyRuleRepository policyRuleRepository) {
        this.policyRuleRepository = policyRuleRepository;
    }

    public PolicyEvaluateResponse evaluate(PolicyEvaluateRequest request) {
        return policyRuleRepository
                .findByIdentityIdAndResourceAndAction(
                        request.identityId(),
                        request.resource(),
                        request.action()
                )
                .stream()
                .min(PRECEDENCE)
                .map(this::toResponse)
                .orElseGet(() -> PolicyEvaluateResponse.of(
                        PolicyDecision.DENY, null, "NO_MATCHING_RULE", POLICY_VERSION
                ));
    }

    private PolicyEvaluateResponse toResponse(PolicyRule rule) {
        boolean allowed = allows(rule);
        return PolicyEvaluateResponse.of(
                allowed ? PolicyDecision.ALLOW : PolicyDecision.DENY,
                AppliedPolicy.from(rule),
                allowed ? "RULE_ALLOW" : "RULE_DENY",
                POLICY_VERSION
        );
    }

    private static boolean allows(PolicyRule rule) {
        return "ALLOW".equalsIgnoreCase(rule.getEffect());
    }
}
