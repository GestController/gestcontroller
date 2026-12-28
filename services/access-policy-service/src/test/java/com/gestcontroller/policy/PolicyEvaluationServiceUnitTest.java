package com.gestcontroller.policy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
        when(policyRuleRepository.findFirstByIdentityIdAndResourceAndAction("id-1", "door-er", "OPEN"))
                .thenReturn(Optional.empty());

        PolicyEvaluateResponse response = policyEvaluationService.evaluate(
                new PolicyEvaluateRequest("id-1", "door-er", "OPEN")
        );

        assertFalse(response.allowed());
        assertEquals("NO_MATCHING_RULE", response.reasonCode());
    }

    @Test
    void allowsWhenMatchingRuleAllows() {
        when(policyRuleRepository.findFirstByIdentityIdAndResourceAndAction("id-1", "door-er", "OPEN"))
                .thenReturn(Optional.of(new PolicyRule("r1", "id-1", "door-er", "OPEN", "ALLOW")));

        PolicyEvaluateResponse response = policyEvaluationService.evaluate(
                new PolicyEvaluateRequest("id-1", "door-er", "OPEN")
        );

        assertTrue(response.allowed());
        assertEquals("RULE_ALLOW", response.reasonCode());
    }
}
