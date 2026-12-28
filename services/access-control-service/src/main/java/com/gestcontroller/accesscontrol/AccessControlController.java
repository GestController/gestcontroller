package com.gestcontroller.accesscontrol;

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
@RequestMapping("/api/access")
public class AccessControlController {

    private final ObjectProvider<AccessDecisionService> accessDecisionService;

    public AccessControlController(ObjectProvider<AccessDecisionService> accessDecisionService) {
        this.accessDecisionService = accessDecisionService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of(
            "service", "access-control-service",
            "status", "UP"
        );
    }

    @PostMapping("/decisions")
    public AccessDecisionResponse decide(@Valid @RequestBody AccessDecisionRequest request) {
        AccessDecisionService service = accessDecisionService.getIfAvailable();
        if (service == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "DECISION_STORE_UNAVAILABLE");
        }
        return service.decide(request);
    }
}
