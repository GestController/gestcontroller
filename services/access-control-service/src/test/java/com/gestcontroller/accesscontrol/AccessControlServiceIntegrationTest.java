package com.gestcontroller.accesscontrol;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@Tag("integration")
@SpringBootTest
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class AccessControlServiceIntegrationTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void contextLoadsWithControllerBean() {
        assertNotNull(applicationContext.getBean(AccessControlController.class));
    }
}
