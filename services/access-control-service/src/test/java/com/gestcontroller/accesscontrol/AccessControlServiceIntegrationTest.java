package com.gestcontroller.accesscontrol;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@Tag("integration")
@SpringBootTest
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class AccessControlServiceIntegrationTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private AccessDecisionService accessDecisionService;

    @Autowired
    private AccessDecisionRepository accessDecisionRepository;

    @Autowired
    private DecisionOutboxRepository decisionOutboxRepository;

    @MockBean
    private PolicyEvaluationClient policyEvaluationClient;

    @Test
    void contextLoadsWithControllerAndDecisionService() {
        assertNotNull(applicationContext.getBean(AccessControlController.class));
        assertNotNull(accessDecisionService);
    }

    @Test
    void persistsDecisionAndOutboxWhenPolicyAllows() {
        when(policyEvaluationClient.evaluate("nurse-1", "door-er", "OPEN"))
                .thenReturn(new PolicyEvaluateResponse(true, "RULE_ALLOW", 1L));

        AccessDecisionResponse response = accessDecisionService.decide(
                new AccessDecisionRequest("nurse-1", "door-er", "OPEN")
        );

        AccessDecision stored = accessDecisionRepository.findById(response.decisionId()).orElseThrow();
        assertEquals("ALLOW", stored.getDecision());
        assertEquals(1, decisionOutboxRepository.findAll().stream()
                .filter(event -> event.getDecisionId().equals(response.decisionId()))
                .count());
    }
}
