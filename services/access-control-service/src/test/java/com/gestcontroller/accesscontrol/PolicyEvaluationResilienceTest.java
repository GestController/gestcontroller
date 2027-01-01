package com.gestcontroller.accesscontrol;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

@Tag("resilience")
@SpringBootTest
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class PolicyEvaluationResilienceTest {

    private static final AtomicInteger REQUEST_COUNT = new AtomicInteger();
    private static final AtomicReference<PolicyServerBehavior> BEHAVIOR =
            new AtomicReference<>(PolicyServerBehavior.ALLOW);
    private static HttpServer policyServer;

    @Autowired
    private AccessDecisionService accessDecisionService;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @MockBean
    private DecisionEventTransport decisionEventTransport;

    @DynamicPropertySource
    static void policyServiceProperties(DynamicPropertyRegistry registry) throws IOException {
        policyServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        policyServer.createContext("/api/policies/evaluate", PolicyEvaluationResilienceTest::handleEvaluate);
        policyServer.setExecutor(java.util.concurrent.Executors.newCachedThreadPool());
        policyServer.start();
        registry.add(
                "gestcontroller.policy.base-url",
                () -> "http://127.0.0.1:" + policyServer.getAddress().getPort()
        );
    }

    @AfterAll
    static void stopPolicyServer() {
        if (policyServer != null) {
            policyServer.stop(0);
        }
    }

    @BeforeEach
    void resetPolicyServerAndCircuit() {
        REQUEST_COUNT.set(0);
        BEHAVIOR.set(PolicyServerBehavior.ALLOW);
        circuitBreaker().reset();
    }

    @Test
    void allowsWhenPolicyServiceResponds() {
        AccessDecisionResponse response = decide("nurse-allow");

        assertEquals("ALLOW", response.decision());
        assertEquals("RULE_ALLOW", response.reason());
        assertEquals("access.granted", response.eventType());
        assertEquals(1, REQUEST_COUNT.get());
        verify(decisionEventTransport, timeout(1000)).publish(any(AccessDecisionEvent.class));
    }

    @Test
    void retriesTransientServerErrorThenAllows() {
        BEHAVIOR.set(PolicyServerBehavior.FAIL_ONCE_THEN_ALLOW);

        AccessDecisionResponse response = decide("nurse-retry");

        assertEquals("ALLOW", response.decision());
        assertEquals("RULE_ALLOW", response.reason());
        assertEquals(2, REQUEST_COUNT.get());
    }

    @Test
    void deniesWhenPolicyServiceTimesOut() {
        BEHAVIOR.set(PolicyServerBehavior.TIMEOUT);

        AccessDecisionResponse response = decide("nurse-timeout");

        assertEquals("DENY", response.decision());
        assertEquals("POLICY_UNAVAILABLE", response.reason());
        assertEquals("access.denied", response.eventType());
        assertEquals(2, REQUEST_COUNT.get());
        verify(decisionEventTransport, timeout(1000)).publish(any(AccessDecisionEvent.class));
    }

    @Test
    void deniesWhenRetriesAreExhausted() {
        BEHAVIOR.set(PolicyServerBehavior.SERVER_ERROR);

        AccessDecisionResponse response = decide("nurse-retry-exhausted");

        assertEquals("DENY", response.decision());
        assertEquals("POLICY_UNAVAILABLE", response.reason());
        assertEquals(2, REQUEST_COUNT.get());
    }

    @Test
    void deniesImmediatelyWhenCircuitIsOpen() {
        BEHAVIOR.set(PolicyServerBehavior.SERVER_ERROR);

        for (int i = 0; i < 4; i++) {
            AccessDecisionResponse failed = decide("nurse-open-" + i);
            assertEquals("DENY", failed.decision());
            assertEquals("POLICY_UNAVAILABLE", failed.reason());
        }

        assertEquals(CircuitBreaker.State.OPEN, circuitBreaker().getState());
        int requestsAfterOpen = REQUEST_COUNT.get();

        AccessDecisionResponse openCircuitResponse = decide("nurse-open-circuit");

        assertEquals("DENY", openCircuitResponse.decision());
        assertEquals("POLICY_UNAVAILABLE", openCircuitResponse.reason());
        assertEquals("access.denied", openCircuitResponse.eventType());
        assertEquals(requestsAfterOpen, REQUEST_COUNT.get());
        verify(decisionEventTransport, timeout(1000).atLeastOnce()).publish(any(AccessDecisionEvent.class));
    }

    @Test
    void halfOpenProbeCanCloseCircuitAfterPolicyServiceRecovers() throws InterruptedException {
        BEHAVIOR.set(PolicyServerBehavior.SERVER_ERROR);
        for (int i = 0; i < 4; i++) {
            decide("nurse-half-" + i);
        }
        assertEquals(CircuitBreaker.State.OPEN, circuitBreaker().getState());

        Thread.sleep(1100);
        BEHAVIOR.set(PolicyServerBehavior.ALLOW);

        AccessDecisionResponse recovered = decide("nurse-recovered");

        assertEquals("ALLOW", recovered.decision());
        assertEquals("RULE_ALLOW", recovered.reason());
        assertEquals(CircuitBreaker.State.CLOSED, circuitBreaker().getState());
        assertTrue(REQUEST_COUNT.get() > 0);
    }

    private AccessDecisionResponse decide(String identityId) {
        return accessDecisionService.decide(new AccessDecisionRequest(identityId, "door-er", "OPEN"));
    }

    private CircuitBreaker circuitBreaker() {
        return circuitBreakerRegistry.circuitBreaker("policyService");
    }

    private static void handleEvaluate(HttpExchange exchange) throws IOException {
        REQUEST_COUNT.incrementAndGet();
        exchange.getRequestBody().readAllBytes();
        PolicyServerBehavior behavior = BEHAVIOR.get();
        switch (behavior) {
            case TIMEOUT -> sleepPastClientTimeout();
            case SERVER_ERROR -> writeResponse(exchange, 500, "{\"error\":\"unavailable\"}");
            case FAIL_ONCE_THEN_ALLOW -> {
                if (REQUEST_COUNT.get() == 1) {
                    writeResponse(exchange, 500, "{\"error\":\"unavailable\"}");
                } else {
                    writeAllow(exchange);
                }
            }
            case ALLOW -> writeAllow(exchange);
        }
        exchange.close();
    }

    private static void writeAllow(HttpExchange exchange) throws IOException {
        writeResponse(exchange, 200, """
                {"allowed":true,"reasonCode":"RULE_ALLOW","policyVersion":1}
                """);
    }

    private static void writeResponse(HttpExchange exchange, int status, String body) throws IOException {
        byte[] payload = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, payload.length);
        exchange.getResponseBody().write(payload);
    }

    private static void sleepPastClientTimeout() {
        try {
            Thread.sleep(800);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private enum PolicyServerBehavior {
        ALLOW,
        SERVER_ERROR,
        FAIL_ONCE_THEN_ALLOW,
        TIMEOUT
    }
}
