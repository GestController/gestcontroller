package com.gestcontroller.accessevent;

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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("functional")
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class AccessEventHealthFunctionalTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RecentAccessDecisionRepository recentAccessDecisionRepository;

    @BeforeEach
    void cleanStore() {
        recentAccessDecisionRepository.deleteAll();
    }

    @Test
    void healthEndpointReturnsOkPayload() throws Exception {
        mockMvc.perform(get("/api/events/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("access-event-service"))
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void consumesDecisionEventAndListsItAsRecent() throws Exception {
        mockMvc.perform(post("/api/events/decisions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "eventId": "evt-fn-1",
                                  "decisionId": "dec-fn-1",
                                  "type": "access.denied",
                                  "version": 1,
                                  "timestamp": "2026-12-27T12:00:00Z",
                                  "identityId": "nurse-2",
                                  "resource": "door-er",
                                  "action": "OPEN",
                                  "decision": "DENY",
                                  "reason": "NO_MATCHING_RULE"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventId").value("evt-fn-1"))
                .andExpect(jsonPath("$.decision").value("DENY"));

        mockMvc.perform(get("/api/events/recent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventId").value("evt-fn-1"))
                .andExpect(jsonPath("$[0].type").value("access.denied"))
                .andExpect(jsonPath("$[0].reason").value("NO_MATCHING_RULE"));
    }

    @Test
    void rejectsIncompleteDecisionEvent() throws Exception {
        mockMvc.perform(post("/api/events/decisions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventId":"evt-fn-2"}
                                """))
                .andExpect(status().isBadRequest());
    }
}
