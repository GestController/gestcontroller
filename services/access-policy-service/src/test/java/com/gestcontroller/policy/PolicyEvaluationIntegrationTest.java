package com.gestcontroller.policy;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class PolicyEvaluationIntegrationTest {

    private static final String EVALUATE_PATH = "/api/policies/evaluate";
    private static final Map<String, String> REQUEST =
            Map.of("identityId", "nurse-1", "resource", "door-er", "action", "OPEN");

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private PolicyRuleRepository policyRuleRepository;

    @BeforeEach
    void cleanRules() {
        policyRuleRepository.deleteAll();
    }

    @Test
    void returnsAllowAndAppliedPolicyFromDatabase() {
        policyRuleRepository.save(new PolicyRule("rule-1", "nurse-1", "door-er", "OPEN", "ALLOW"));

        JsonNode body = evaluate();

        assertEquals("ALLOW", body.get("decision").asText());
        JsonNode policy = body.get("appliedPolicy");
        assertEquals("rule-1", policy.get("id").asText());
        assertEquals("nurse-1", policy.get("identityId").asText());
        assertEquals("door-er", policy.get("resource").asText());
        assertEquals("OPEN", policy.get("action").asText());
        assertEquals("ALLOW", policy.get("effect").asText());
    }

    @Test
    void returnsDenyAndAppliedPolicyFromDatabase() {
        policyRuleRepository.save(new PolicyRule("rule-2", "nurse-1", "door-er", "OPEN", "DENY"));

        JsonNode body = evaluate();

        assertEquals("DENY", body.get("decision").asText());
        assertEquals("rule-2", body.get("appliedPolicy").get("id").asText());
    }

    @Test
    void returnsDenyWithoutPolicyWhenNoStoredRuleMatches() {
        policyRuleRepository.saveAll(List.of(
                new PolicyRule("other-identity", "nurse-2", "door-er", "OPEN", "ALLOW"),
                new PolicyRule("other-resource", "nurse-1", "door-icu", "OPEN", "ALLOW"),
                new PolicyRule("other-action", "nurse-1", "door-er", "LOCK", "ALLOW")
        ));

        JsonNode body = evaluate();

        assertEquals("DENY", body.get("decision").asText());
        assertTrue(body.get("appliedPolicy").isNull());
        assertEquals("NO_MATCHING_RULE", body.get("reasonCode").asText());
    }

    @Test
    void appliesDenyRuleWhenStoredRulesConflict() {
        policyRuleRepository.saveAll(List.of(
                new PolicyRule("rule-a", "nurse-1", "door-er", "OPEN", "ALLOW"),
                new PolicyRule("rule-b", "nurse-1", "door-er", "OPEN", "DENY")
        ));

        JsonNode body = evaluate();

        assertEquals("DENY", body.get("decision").asText());
        assertEquals("rule-b", body.get("appliedPolicy").get("id").asText());
    }

    @Test
    void keepsFieldsReadByAccessControlService() {
        policyRuleRepository.save(new PolicyRule("rule-1", "nurse-1", "door-er", "OPEN", "ALLOW"));

        // Same client setup and response shape as access-control-service.
        LegacyResponse response = RestClient.builder()
                .baseUrl(restTemplate.getRootUri())
                .build()
                .post()
                .uri(EVALUATE_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .body(REQUEST)
                .retrieve()
                .body(LegacyResponse.class);

        assertEquals(new LegacyResponse(true, "RULE_ALLOW", 1L), response);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"resource\":\"door-er\",\"action\":\"OPEN\"}",
            "{\"identityId\":\"nurse-1\",\"resource\":\" \",\"action\":\"OPEN\"}",
            "{\"identityId\":\"nurse-1\",\"resource\":\"door-er\",\"action\":\"\"}"
    })
    void rejectsIncompleteRequest(String json) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<String> response =
                restTemplate.postForEntity(EVALUATE_PATH, new HttpEntity<>(json, headers), String.class);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void healthEndpointRemainsAvailable() {
        ResponseEntity<JsonNode> response = restTemplate.getForEntity("/api/policies/health", JsonNode.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("UP", response.getBody().get("status").asText());
    }

    private JsonNode evaluate() {
        ResponseEntity<JsonNode> response = restTemplate.postForEntity(EVALUATE_PATH, REQUEST, JsonNode.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        return response.getBody();
    }

    private record LegacyResponse(boolean allowed, String reasonCode, long policyVersion) {
    }
}
