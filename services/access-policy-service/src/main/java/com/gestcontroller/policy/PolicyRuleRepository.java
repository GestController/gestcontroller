package com.gestcontroller.policy;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PolicyRuleRepository extends JpaRepository<PolicyRule, String> {

    Optional<PolicyRule> findFirstByIdentityIdAndResourceAndAction(
            String identityId,
            String resource,
            String action
    );
}
