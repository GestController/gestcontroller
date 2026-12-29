package com.gestcontroller.accesscontrol;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Profile("!ci")
public class AccessDecisionService {

    static final String ALLOW = "ALLOW";
    static final String DENY = "DENY";
    static final String EVENT_GRANTED = "access.granted";
    static final String EVENT_DENIED = "access.denied";

    private static final Logger log = LoggerFactory.getLogger(AccessDecisionService.class);

    private final PolicyEvaluationClient policyEvaluationClient;
    private final AccessDecisionRepository accessDecisionRepository;
    private final DecisionOutboxRepository decisionOutboxRepository;
    private final DecisionEventPublisher decisionEventPublisher;
    private final ObjectMapper objectMapper;
    private final long cacheTtlMs;
    private final ConcurrentHashMap<String, CachedPolicy> cache = new ConcurrentHashMap<>();

    public AccessDecisionService(
            PolicyEvaluationClient policyEvaluationClient,
            AccessDecisionRepository accessDecisionRepository,
            DecisionOutboxRepository decisionOutboxRepository,
            DecisionEventPublisher decisionEventPublisher,
            ObjectMapper objectMapper,
            @org.springframework.beans.factory.annotation.Value("${gestcontroller.policy.cache-ttl-ms:5000}") long cacheTtlMs
    ) {
        this.policyEvaluationClient = policyEvaluationClient;
        this.accessDecisionRepository = accessDecisionRepository;
        this.decisionOutboxRepository = decisionOutboxRepository;
        this.decisionEventPublisher = decisionEventPublisher;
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
        String eventId = UUID.randomUUID().toString();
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
                eventId,
                decisionId,
                eventType,
                toPayload(eventId, decisionId, request, decision, reason, eventType, now),
                now
        ));

        publishAfterCommit(eventId);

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

    private void publishAfterCommit(String eventId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    try {
                        decisionEventPublisher.publish(eventId);
                    } catch (RuntimeException ex) {
                        log.error("Failed to publish decision event after commit eventId={}", eventId, ex);
                    }
                }
            });
            return;
        }
        decisionEventPublisher.publish(eventId);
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
            String eventId,
            String decisionId,
            AccessDecisionRequest request,
            String decision,
            String reason,
            String eventType,
            Instant timestamp
    ) {
        try {
            return objectMapper.writeValueAsString(new AccessDecisionEvent(
                    eventId,
                    decisionId,
                    eventType,
                    AccessDecisionEvent.CONTRACT_VERSION,
                    timestamp.toString(),
                    request.identityId(),
                    request.resource(),
                    request.action(),
                    decision,
                    reason
            ));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Unable to serialize decision event", ex);
        }
    }

    private record CachedPolicy(PolicyEvaluateResponse response, long expiresAtMs) {
    }
}
