package com.gestcontroller.accessevent;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/events")
public class AccessEventController {

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of(
            "service", "access-event-service",
            "status", "UP"
        );
    }
}
