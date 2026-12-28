package com.gestcontroller.accesscontrol;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Profile("!ci")
public class AccessDecisionService {

    static final String ALLOW = "ALLOW";
    static final String DENY = "DENY";
    static final String EVENT_GRANTED = "access.granted";
    static final String EVENT_DENIED = "access.denied";

    private final PolicyEvaluationClient policyEvaluationClient;
    private final AccessDecisionRepository accessDecisionRepository;
    private final DecisionOutboxRepository decisionOutboxRepository;
    private final ObjectMapper objectMapper;
    private final long cacheTtlMs;
    private final ConcurrentHashMap<String, CachedPolicy> cache = new ConcurrentHashMap<>();

    public AccessDecisionService(
            PolicyEvaluationClient policyEvaluationClient,
            AccessDecisionRepository accessDecisionRepository,
            DecisionOutboxRepository decisionOutboxRepository,
            ObjectMapper objectMapper,
            @org.springframework.beans.factory.annotation.Value("${gestcontroller.policy.cache-ttl-ms:5000}") long cacheTtlMs
    ) {
        this.policyEvaluationClient = policyEvaluationClient;
        this.accessDecisionRepository = accessDecisionRepository;
        this.decisionOutboxRepository = decisionOutboxRepository;
        this.objectMapper = objectMapper;
        this.cacheTtlMs = cacheTtlMs;
    }

    @Transactional
    public AccessDecisionResponse decide(AccessDecisionRequest request) {
        PolicyEvaluateResponse policy = resolvePolicy(request);
        boolean allowed = policy != null && policy.allowed();
        String decision = allowed ? ALLOW : DENY;
        String reason = resolveReason(policy, allowed);
        String eventType = allowed ? EVENT_GRANTED : EVENT_DENIED;
        String decisionId = UUID.randomUUID().toString();
        Instant now = Instant.now();

        accessDecisionRepository.save(new AccessDecision(
                decisionId,
                request.identityId(),
                request.resource(),
                request.action(),
                decision,
                reason,
                now
        ));

        decisionOutboxRepository.save(new DecisionOutboxEvent(
                UUID.randomUUID().toString(),
                decisionId,
                eventType,
                toPayload(decisionId, request, decision, reason, eventType, now),
                now
        ));

        return new AccessDecisionResponse(
                decisionId,
                request.identityId(),
                request.resource(),
                request.action(),
                decision,
                reason,
                eventType
        );
    }

    private PolicyEvaluateResponse resolvePolicy(AccessDecisionRequest request) {
        String key = request.identityId() + "|" + request.resource() + "|" + request.action();
        CachedPolicy cached = cache.get(key);
        long now = System.currentTimeMillis();
        if (cached != null && cached.expiresAtMs() > now) {
            return cached.response();
        }

        PolicyEvaluateResponse response;
        try {
            response = policyEvaluationClient.evaluate(
                    request.identityId(),
                    request.resource(),
                    request.action()
            );
        } catch (RuntimeException ex) {
            return new PolicyEvaluateResponse(false, "POLICY_UNAVAILABLE", 0L);
        }

        if (response == null || response.reasonCode() == null || response.reasonCode().isBlank()) {
            return new PolicyEvaluateResponse(false, "POLICY_UNAVAILABLE", 0L);
        }

        if (!"POLICY_UNAVAILABLE".equals(response.reasonCode())) {
            cache.put(key, new CachedPolicy(response, now + cacheTtlMs));
        }
        return response;
    }

    private String resolveReason(PolicyEvaluateResponse policy, boolean allowed) {
        if (policy == null || policy.reasonCode() == null || policy.reasonCode().isBlank()) {
            return "POLICY_UNAVAILABLE";
        }
        if (!allowed && policy.allowed()) {
            return "POLICY_UNAVAILABLE";
        }
        return policy.reasonCode();
    }

    private String toPayload(
            String decisionId,
            AccessDecisionRequest request,
            String decision,
            String reason,
            String eventType,
            Instant timestamp
    ) {
        try {
            return objectMapper.writeValueAsString(Map.of(
                    "eventId", UUID.randomUUID().toString(),
                    "decisionId", decisionId,
                    "type", eventType,
                    "version", 1,
                    "timestamp", timestamp.toString(),
                    "identityId", request.identityId(),
                    "resource", request.resource(),
                    "action", request.action(),
                    "decision", decision,
                    "reason", reason
            ));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Unable to serialize decision event", ex);
        }
    }

    private record CachedPolicy(PolicyEvaluateResponse response, long expiresAtMs) {
    }
}
