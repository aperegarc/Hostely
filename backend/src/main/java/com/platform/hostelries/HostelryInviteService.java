package com.platform.hostelries;

import com.platform.analytics.AnalyticsEventType;
import com.platform.analytics.AnalyticsService;
import com.platform.hostelries.dto.InviteDistributorRequest;
import com.platform.notify.MarketplaceMailService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
public class HostelryInviteService {

    private final HostelryService hostelryService;
    private final MarketplaceMailService marketplaceMailService;
    private final AnalyticsService analyticsService;

    public HostelryInviteService(
            HostelryService hostelryService,
            MarketplaceMailService marketplaceMailService,
            AnalyticsService analyticsService
    ) {
        this.hostelryService = hostelryService;
        this.marketplaceMailService = marketplaceMailService;
        this.analyticsService = analyticsService;
    }

    @Transactional
    public void invite(UUID userId, InviteDistributorRequest request) {
        Hostelry hostelry = hostelryService.requireMine(userId);
        marketplaceMailService.inviteDistributor(
                request.email(),
                hostelry.getTradeName(),
                hostelry.getCity()
        );
        analyticsService.record(
                AnalyticsEventType.DISTRIBUTOR_INVITED,
                userId,
                hostelry.getId(),
                Map.of("emailDomain", domainOf(request.email()))
        );
    }

    private static String domainOf(String email) {
        int at = email.indexOf('@');
        return at >= 0 ? email.substring(at + 1) : "unknown";
    }
}
