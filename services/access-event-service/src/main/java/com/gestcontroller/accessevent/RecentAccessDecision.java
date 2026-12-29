package com.gestcontroller.accessevent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "recent_access_decision")
public class RecentAccessDecision {

    @Id
    @Column(name = "event_id")
    private String eventId;

    @Column(name = "decision_id", nullable = false)
    private String decisionId;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(nullable = false)
    private int version;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "identity_id", nullable = false)
    private String identityId;

    @Column(nullable = false)
    private String resource;

    @Column(nullable = false)
    private String action;

    @Column(nullable = false)
    private String decision;

    @Column(nullable = false)
    private String reason;

    @Column(name = "consumed_at", nullable = false)
    private Instant consumedAt;

    protected RecentAccessDecision() {
    }

    public RecentAccessDecision(
            String eventId,
            String decisionId,
            String eventType,
            int version,
            Instant occurredAt,
            String identityId,
            String resource,
            String action,
            String decision,
            String reason,
            Instant consumedAt
    ) {
        this.eventId = eventId;
        this.decisionId = decisionId;
        this.eventType = eventType;
        this.version = version;
        this.occurredAt = occurredAt;
        this.identityId = identityId;
        this.resource = resource;
        this.action = action;
        this.decision = decision;
        this.reason = reason;
        this.consumedAt = consumedAt;
    }

    public String getEventId() {
        return eventId;
    }

    public String getDecisionId() {
        return decisionId;
    }

    public String getEventType() {
        return eventType;
    }

    public int getVersion() {
        return version;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getIdentityId() {
        return identityId;
    }

    public String getResource() {
        return resource;
    }

    public String getAction() {
        return action;
    }

    public String getDecision() {
        return decision;
    }

    public String getReason() {
        return reason;
    }

    public Instant getConsumedAt() {
        return consumedAt;
    }
}
