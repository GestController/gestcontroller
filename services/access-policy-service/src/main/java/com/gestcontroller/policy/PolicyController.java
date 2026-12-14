package com.gestcontroller.policy;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/policies")
public class PolicyController {

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of(
            "service", "access-policy-service",
            "status", "UP"
        );
    }
}
