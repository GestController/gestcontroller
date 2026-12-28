package com.gestcontroller.policy;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!ci")
public class PolicyEvaluationService {

    static final long POLICY_VERSION = 1L;

    private final PolicyRuleRepository policyRuleRepository;

    public PolicyEvaluationService(PolicyRuleRepository policyRuleRepository) {
        this.policyRuleRepository = policyRuleRepository;
    }

    public PolicyEvaluateResponse evaluate(PolicyEvaluateRequest request) {
        return policyRuleRepository
                .findFirstByIdentityIdAndResourceAndAction(
                        request.identityId(),
                        request.resource(),
                        request.action()
                )
                .map(this::toResponse)
                .orElseGet(() -> new PolicyEvaluateResponse(false, "NO_MATCHING_RULE", POLICY_VERSION));
    }

    private PolicyEvaluateResponse toResponse(PolicyRule rule) {
        boolean allowed = "ALLOW".equalsIgnoreCase(rule.getEffect());
        String reason = allowed ? "RULE_ALLOW" : "RULE_DENY";
        return new PolicyEvaluateResponse(allowed, reason, POLICY_VERSION);
    }
}
