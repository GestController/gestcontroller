package com.gestcontroller.accesscontrol;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("functional")
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class AccessControlHealthFunctionalTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PolicyEvaluationClient policyEvaluationClient;

    @Test
    void healthEndpointReturnsOkPayload() throws Exception {
        mockMvc.perform(get("/api/access/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("access-control-service"))
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void decisionEndpointReturnsAllowPayload() throws Exception {
        when(policyEvaluationClient.evaluate("nurse-1", "door-er", "OPEN"))
                .thenReturn(new PolicyEvaluateResponse(true, "RULE_ALLOW", 1L));

        mockMvc.perform(post("/api/access/decisions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identityId":"nurse-1","resource":"door-er","action":"OPEN"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("ALLOW"))
                .andExpect(jsonPath("$.reason").value("RULE_ALLOW"))
                .andExpect(jsonPath("$.eventType").value("access.granted"));
    }

    @Test
    void decisionEndpointRejectsIncompletePayload() throws Exception {
        mockMvc.perform(post("/api/access/decisions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identityId":"nurse-1"}
                                """))
                .andExpect(status().isBadRequest());
    }
}
