package com.gestcontroller.accesscontrol;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "decision_outbox")
public class DecisionOutboxEvent {

    @Id
    private String id;

    @Column(name = "decision_id", nullable = false)
    private String decisionId;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(nullable = false, length = 2000)
    private String payload;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    protected DecisionOutboxEvent() {
    }

    public DecisionOutboxEvent(
            String id,
            String decisionId,
            String eventType,
            String payload,
            Instant createdAt
    ) {
        this.id = id;
        this.decisionId = decisionId;
        this.eventType = eventType;
        this.payload = payload;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getDecisionId() {
        return decisionId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getPayload() {
        return payload;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public void markPublished(Instant publishedAt) {
        this.publishedAt = publishedAt;
    }
}
