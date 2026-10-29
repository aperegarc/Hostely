package com.platform.needs;

import com.platform.matching.MatchingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Component
public class NeedExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(NeedExpiryJob.class);

    private final NeedRepository needRepository;
    private final MatchingService matchingService;

    public NeedExpiryJob(NeedRepository needRepository, MatchingService matchingService) {
        this.needRepository = needRepository;
        this.matchingService = matchingService;
    }

    @Scheduled(fixedDelayString = "PT15M")
    @Transactional
    public void expireDueNeeds() {
        List<Need> due = needRepository.findByStatusAndExpiresAtLessThanEqual(NeedStatus.ACTIVE, Instant.now());
        for (Need need : due) {
            need.setStatus(NeedStatus.EXPIRED);
            matchingService.recomputeForNeed(need.getId());
        }
        if (!due.isEmpty()) {
            log.info("Expired {} needs past their deadline", due.size());
        }
    }
}
