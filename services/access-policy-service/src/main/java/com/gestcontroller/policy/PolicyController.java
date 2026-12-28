package com.gestcontroller.policy;

import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/policies")
public class PolicyController {

    private final ObjectProvider<PolicyEvaluationService> policyEvaluationService;

    public PolicyController(ObjectProvider<PolicyEvaluationService> policyEvaluationService) {
        this.policyEvaluationService = policyEvaluationService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of(
            "service", "access-policy-service",
            "status", "UP"
        );
    }

    @PostMapping("/evaluate")
    public PolicyEvaluateResponse evaluate(@Valid @RequestBody PolicyEvaluateRequest request) {
        PolicyEvaluationService service = policyEvaluationService.getIfAvailable();
        if (service == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "POLICY_STORE_UNAVAILABLE");
        }
        return service.evaluate(request);
    }
}
