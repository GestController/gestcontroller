package com.gestcontroller.policy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class PolicyEvaluationServiceUnitTest {

    @Mock
    private PolicyRuleRepository policyRuleRepository;

    @InjectMocks
    private PolicyEvaluationService policyEvaluationService;

    @Test
    void deniesWhenNoRuleMatches() {
        givenRules();

        PolicyEvaluateResponse response = evaluate();

        assertFalse(response.allowed());
        assertEquals(PolicyDecision.DENY, response.decision());
        assertNull(response.appliedPolicy());
        assertEquals("NO_MATCHING_RULE", response.reasonCode());
    }

    @Test
    void allowsWhenMatchingRuleAllows() {
        givenRules(rule("r1", "ALLOW"));

        PolicyEvaluateResponse response = evaluate();

        assertTrue(response.allowed());
        assertEquals(PolicyDecision.ALLOW, response.decision());
        assertEquals(new AppliedPolicy("r1", "id-1", "door-er", "OPEN", "ALLOW"), response.appliedPolicy());
        assertEquals("RULE_ALLOW", response.reasonCode());
    }

    @Test
    void deniesWhenMatchingRuleDenies() {
        givenRules(rule("r1", "DENY"));

        PolicyEvaluateResponse response = evaluate();

        assertFalse(response.allowed());
        assertEquals(PolicyDecision.DENY, response.decision());
        assertEquals(new AppliedPolicy("r1", "id-1", "door-er", "OPEN", "DENY"), response.appliedPolicy());
        assertEquals("RULE_DENY", response.reasonCode());
    }

    @Test
    void deniesWhenEffectIsUnknown() {
        givenRules(rule("r1", "MAYBE"));

        PolicyEvaluateResponse response = evaluate();

        assertFalse(response.allowed());
        assertEquals(PolicyDecision.DENY, response.decision());
        assertEquals("r1", response.appliedPolicy().id());
    }

    @Test
    void denyWinsOverAllowWhenRulesConflict() {
        givenRules(rule("r1", "ALLOW"), rule("r2", "DENY"));

        PolicyEvaluateResponse response = evaluate();

        assertFalse(response.allowed());
        assertEquals(PolicyDecision.DENY, response.decision());
        assertEquals("r2", response.appliedPolicy().id());
    }

    @Test
    void appliesLowestIdWhenRulesHaveSameEffect() {
        givenRules(rule("r2", "ALLOW"), rule("r1", "ALLOW"));

        assertEquals("r1", evaluate().appliedPolicy().id());
    }

    private void givenRules(PolicyRule... rules) {
        when(policyRuleRepository.findByIdentityIdAndResourceAndAction("id-1", "door-er", "OPEN"))
                .thenReturn(List.of(rules));
    }

    private PolicyEvaluateResponse evaluate() {
        return policyEvaluationService.evaluate(new PolicyEvaluateRequest("id-1", "door-er", "OPEN"));
    }

    private static PolicyRule rule(String id, String effect) {
        return new PolicyRule(id, "id-1", "door-er", "OPEN", effect);
    }
}
