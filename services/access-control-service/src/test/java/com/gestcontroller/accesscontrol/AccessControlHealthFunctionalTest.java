package com.gestcontroller.accesscontrol;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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

    @Test
    void healthEndpointReturnsOkPayload() throws Exception {
        mockMvc.perform(get("/api/access/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("access-control-service"))
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
