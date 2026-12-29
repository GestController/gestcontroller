package com.gestcontroller.accessevent;

import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/events")
public class AccessEventController {

    private final ObjectProvider<AccessDecisionEventConsumer> accessDecisionEventConsumer;
    private final ObjectProvider<AccessEventQueryService> accessEventQueryService;

    public AccessEventController(
            ObjectProvider<AccessDecisionEventConsumer> accessDecisionEventConsumer,
            ObjectProvider<AccessEventQueryService> accessEventQueryService
    ) {
        this.accessDecisionEventConsumer = accessDecisionEventConsumer;
        this.accessEventQueryService = accessEventQueryService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of(
            "service", "access-event-service",
            "status", "UP"
        );
    }

    @PostMapping("/decisions")
    public RecentAccessDecisionResponse consume(@Valid @RequestBody AccessDecisionEvent event) {
        return requireConsumer().consume(event);
    }

    @GetMapping("/recent")
    public List<RecentAccessDecisionResponse> recent(@RequestParam(required = false) Integer limit) {
        return requireQueryService().findRecent(limit);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> invalidRequest(IllegalArgumentException ex) {
        return Map.of("error", ex.getMessage());
    }

    @ExceptionHandler({PersistenceFailedException.class, DataAccessException.class})
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public Map<String, String> persistenceFailed(RuntimeException ex) {
        return Map.of("error", "EVENT_STORE_UNAVAILABLE");
    }

    private AccessDecisionEventConsumer requireConsumer() {
        AccessDecisionEventConsumer consumer = accessDecisionEventConsumer.getIfAvailable();
        if (consumer == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "EVENT_STORE_UNAVAILABLE");
        }
        return consumer;
    }

    private AccessEventQueryService requireQueryService() {
        AccessEventQueryService queryService = accessEventQueryService.getIfAvailable();
        if (queryService == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "EVENT_STORE_UNAVAILABLE");
        }
        return queryService;
    }
}
