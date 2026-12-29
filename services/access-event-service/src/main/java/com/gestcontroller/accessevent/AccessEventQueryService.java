package com.gestcontroller.accessevent;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Profile("!ci")
public class AccessEventQueryService {

    private final RecentAccessDecisionRepository recentAccessDecisionRepository;
    private final int defaultLimit;
    private final int maxLimit;

    public AccessEventQueryService(
            RecentAccessDecisionRepository recentAccessDecisionRepository,
            @Value("${gestcontroller.events.recent-default-limit:20}") int defaultLimit,
            @Value("${gestcontroller.events.recent-max-limit:100}") int maxLimit
    ) {
        this.recentAccessDecisionRepository = recentAccessDecisionRepository;
        this.defaultLimit = defaultLimit;
        this.maxLimit = maxLimit;
    }

    public List<RecentAccessDecisionResponse> findRecent(Integer limit) {
        int resolvedLimit = resolveLimit(limit);
        return recentAccessDecisionRepository.findAllByOrderByOccurredAtDesc(PageRequest.of(0, resolvedLimit))
                .stream()
                .map(RecentAccessDecisionResponse::from)
                .toList();
    }

    private int resolveLimit(Integer limit) {
        int resolved = limit == null ? defaultLimit : limit;
        if (resolved < 1 || resolved > maxLimit) {
            throw new IllegalArgumentException("limit must be between 1 and " + maxLimit);
        }
        return resolved;
    }
}
