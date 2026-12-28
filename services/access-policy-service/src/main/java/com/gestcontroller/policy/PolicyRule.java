package com.gestcontroller.policy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "policy_rule")
public class PolicyRule {

    @Id
    private String id;

    @Column(name = "identity_id", nullable = false)
    private String identityId;

    @Column(nullable = false)
    private String resource;

    @Column(nullable = false)
    private String action;

    @Column(nullable = false)
    private String effect;

    protected PolicyRule() {
    }

    public PolicyRule(String id, String identityId, String resource, String action, String effect) {
        this.id = id;
        this.identityId = identityId;
        this.resource = resource;
        this.action = action;
        this.effect = effect;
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

    public String getEffect() {
        return effect;
    }
}
