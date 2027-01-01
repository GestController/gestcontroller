package com.gestcontroller.policy;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PolicyRuleRepository extends JpaRepository<PolicyRule, String> {

    List<PolicyRule> findByIdentityIdAndResourceAndAction(
            String identityId,
            String resource,
            String action
    );
}
