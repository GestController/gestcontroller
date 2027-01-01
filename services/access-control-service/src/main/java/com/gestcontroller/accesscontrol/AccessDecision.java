package com.gestcontroller.accesscontrol;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "access_decision")
public class AccessDecision {

    @Id
    private String id;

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

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AccessDecision() {
    }

    public AccessDecision(
            String id,
            String identityId,
            String resource,
            String action,
            String decision,
            String reason,
            Instant createdAt
    ) {
        this.id = id;
        this.identityId = identityId;
        this.resource = resource;
        this.action = action;
        this.decision = decision;
        this.reason = reason;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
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

    public Instant getCreatedAt() {
        return createdAt;
    }
}
