package com.gestcontroller.policy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("functional")
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class PolicyEvaluateFunctionalTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PolicyRuleRepository policyRuleRepository;

    @BeforeEach
    void cleanRules() {
        policyRuleRepository.deleteAll();
    }

    @Test
    void evaluateDeniesWhenNoRuleExists() throws Exception {
        mockMvc.perform(post("/api/policies/evaluate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identityId":"nurse-1","resource":"door-er","action":"OPEN"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allowed").value(false))
                .andExpect(jsonPath("$.decision").value("DENY"))
                .andExpect(jsonPath("$.reasonCode").value("NO_MATCHING_RULE"));
    }

    @Test
    void evaluateAllowsWhenRuleMatches() throws Exception {
        policyRuleRepository.save(new PolicyRule("rule-1", "nurse-1", "door-er", "OPEN", "ALLOW"));

        mockMvc.perform(post("/api/policies/evaluate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identityId":"nurse-1","resource":"door-er","action":"OPEN"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allowed").value(true))
                .andExpect(jsonPath("$.decision").value("ALLOW"))
                .andExpect(jsonPath("$.appliedPolicy.id").value("rule-1"))
                .andExpect(jsonPath("$.reasonCode").value("RULE_ALLOW"));
    }
}
