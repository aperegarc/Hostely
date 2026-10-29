package com.platform.leads;

import com.platform.analytics.AnalyticsEventType;
import com.platform.analytics.AnalyticsService;
import com.platform.matching.Match;
import com.platform.matching.MatchRepository;
import com.platform.matching.MatchStatus;
import com.platform.notify.MarketplaceMailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
public class InterestReminderJob {

    private static final Logger log = LoggerFactory.getLogger(InterestReminderJob.class);

    private final MatchRepository matchRepository;
    private final MarketplaceMailService marketplaceMailService;
    private final AnalyticsService analyticsService;

    public InterestReminderJob(
            MatchRepository matchRepository,
            MarketplaceMailService marketplaceMailService,
            AnalyticsService analyticsService
    ) {
        this.matchRepository = matchRepository;
        this.marketplaceMailService = marketplaceMailService;
        this.analyticsService = analyticsService;
    }

    @Scheduled(fixedDelayString = "PT1H")
    @Transactional
    public void remindStaleInterest() {
        Instant cutoff = Instant.now().minus(7, ChronoUnit.DAYS);
        List<Match> due = matchRepository.findInterestRemindersDue(MatchStatus.INTERESTED, cutoff);
        int sent = 0;
        for (Match match : due) {
            if (!match.hasActiveNeed()) {
                continue;
            }
            marketplaceMailService.remindDistributorOfInterest(match);
            match.setInterestReminderSentAt(Instant.now());
            analyticsService.record(
                    AnalyticsEventType.INTEREST_REMINDED,
                    match.getDistributor().getUser().getId(),
                    match.getId()
            );
            sent++;
        }
        if (sent > 0) {
            log.info("Sent {} interest reminders", sent);
        }
    }
}
