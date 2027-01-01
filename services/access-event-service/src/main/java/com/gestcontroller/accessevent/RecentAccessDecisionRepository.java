package com.gestcontroller.accessevent;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecentAccessDecisionRepository extends JpaRepository<RecentAccessDecision, String> {

    List<RecentAccessDecision> findAllByOrderByOccurredAtDesc(Pageable pageable);
}
