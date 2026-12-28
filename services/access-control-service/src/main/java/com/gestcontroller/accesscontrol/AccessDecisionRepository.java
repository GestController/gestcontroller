package com.gestcontroller.accesscontrol;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AccessDecisionRepository extends JpaRepository<AccessDecision, String> {
}
