package com.gestcontroller.accesscontrol;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

@Component
public class PolicyEvaluationClient {

    private final RestClient restClient;

    public PolicyEvaluationClient(
            @Value("${gestcontroller.policy.base-url:http://localhost:8082}") String baseUrl,
            @Value("${gestcontroller.policy.timeout-ms:2000}") long timeoutMs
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
    }

    @CircuitBreaker(name = "policyService", fallbackMethod = "failClosed")
    public PolicyEvaluateResponse evaluate(String identityId, String resource, String action) {
        try {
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
                return failClosed(identityId, resource, action, new IllegalStateException("empty policy response"));
            }
            return response;
        } catch (RestClientException ex) {
            throw ex;
        }
    }

    PolicyEvaluateResponse failClosed(String identityId, String resource, String action, Throwable error) {
        return new PolicyEvaluateResponse(false, "POLICY_UNAVAILABLE", 0L);
    }
}
