package com.gestcontroller.accesscontrol;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.function.Supplier;

@Component
public class PolicyEvaluationClient {

    private final RestClient restClient;
    private final CircuitBreaker circuitBreaker;
    private final Retry retry;

    public PolicyEvaluationClient(
            @Value("${gestcontroller.policy.base-url:http://localhost:8082}") String baseUrl,
            @Value("${gestcontroller.policy.timeout-ms:2000}") long timeoutMs,
            CircuitBreakerRegistry circuitBreakerRegistry,
            RetryRegistry retryRegistry
    ) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(timeoutMs))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofMillis(timeoutMs));
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
        this.circuitBreaker = circuitBreakerRegistry.circuitBreaker("policyService");
        this.retry = retryRegistry.retry("policyService");
    }

    public PolicyEvaluateResponse evaluate(String identityId, String resource, String action) {
        Supplier<PolicyEvaluateResponse> decorated = Retry.decorateSupplier(
                retry,
                () -> callPolicyService(identityId, resource, action)
        );
        decorated = CircuitBreaker.decorateSupplier(circuitBreaker, decorated);
        try {
            return decorated.get();
        } catch (RuntimeException ex) {
            return failClosed(identityId, resource, action, ex);
        }
    }

    private PolicyEvaluateResponse callPolicyService(String identityId, String resource, String action) {
        PolicyEvaluateResponse response = restClient.post()
                .uri("/api/policies/evaluate")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "identityId", identityId,
                        "resource", resource,
                        "action", action
                ))
                .retrieve()
                .body(PolicyEvaluateResponse.class);

        if (response == null || response.reasonCode() == null || response.reasonCode().isBlank()) {
            throw new RestClientException("empty policy response");
        }
        return response;
    }

    PolicyEvaluateResponse failClosed(String identityId, String resource, String action, Throwable error) {
        return new PolicyEvaluateResponse(false, "POLICY_UNAVAILABLE", 0L);
    }
}
