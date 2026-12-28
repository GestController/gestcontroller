package com.gestcontroller.accesscontrol;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DecisionOutboxRepository extends JpaRepository<DecisionOutboxEvent, String> {

    List<DecisionOutboxEvent> findByPublishedAtIsNull();
}
