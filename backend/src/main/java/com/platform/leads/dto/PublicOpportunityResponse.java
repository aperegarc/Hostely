package com.platform.leads.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.platform.catalog.dto.CatalogItemResponse;
import com.platform.hostelries.Hostelry;
import com.platform.hostelries.dto.HostelryShowcaseResponse;
import com.platform.leads.LeadUnlock;
import com.platform.matching.DealOutcome;
import com.platform.matching.Match;
import com.platform.matching.MatchStatus;
import com.platform.needs.dto.NeedResponse;
import com.platform.ratings.dto.RatingSummaryResponse;
import com.platform.reports.dto.OpportunityReportView;

import java.util.List;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PublicOpportunityResponse(
        UUID id,
        MatchStatus status,
        CatalogItemResponse establishmentType,
        String city,
        String province,
        String tradeName,
        List<NeedResponse> needs,
        boolean compatibleWithZone,
        boolean compatibleWithCategory,
        boolean compatibleWithEstablishmentType,
        boolean unlocked,
        boolean hosteleroInterested,
        boolean catalogAvailable,
        boolean introductionSent,
        RatingSummaryResponse rating,
        Integer myScore,
        HostelryContactResponse contact,
        MailDeliveryResponse mail,
        OpportunityReportView report,
        HostelryShowcaseResponse showcase,
        Integer otherProviders,
        DealOutcome outcome
) {
    public static PublicOpportunityResponse publicView(Match match) {
        return from(match, false);
    }

    public static PublicOpportunityResponse from(
            Match match,
            boolean includeContact,
            RatingSummaryResponse rating,
            Integer myScore,
            MailDeliveryResponse mail
    ) {
        return from(match, includeContact, rating, myScore, mail, null, null);
    }

    public static PublicOpportunityResponse from(
            Match match,
            boolean includeContact,
            RatingSummaryResponse rating,
            Integer myScore,
            MailDeliveryResponse mail,
            OpportunityReportView report
    ) {
        return from(match, includeContact, rating, myScore, mail, report, null);
    }

    public static PublicOpportunityResponse from(
            Match match,
            boolean includeContact,
            RatingSummaryResponse rating,
            Integer myScore,
            MailDeliveryResponse mail,
            OpportunityReportView report,
            HostelryShowcaseResponse showcase
    ) {
        return from(match, includeContact, rating, myScore, mail, report, showcase, null);
    }

    /**
     * @param otherProviders distributors other than this one the hostelero is connected with right now
     */
    public static PublicOpportunityResponse from(
            Match match,
            boolean includeContact,
            RatingSummaryResponse rating,
            Integer myScore,
            MailDeliveryResponse mail,
            OpportunityReportView report,
            HostelryShowcaseResponse showcase,
            Integer otherProviders
    ) {
        Hostelry hostelry = match.getHostelry();
        boolean unlocked = match.getStatus() == MatchStatus.UNLOCKED
                || match.getStatus() == MatchStatus.CONTACTED;
        boolean hosteleroInterested = match.getStatus() != MatchStatus.OPEN
                && match.getStatus() != MatchStatus.CLOSED;
        return new PublicOpportunityResponse(
                match.getId(),
                match.getStatus(),
                CatalogItemResponse.from(hostelry.getEstablishmentType()),
                hostelry.getCity(),
                hostelry.getProvince(),
                includeContact && unlocked ? hostelry.getTradeName() : null,
                match.activeNeeds().stream().map(NeedResponse::from).toList(),
                match.isMatchedOnLocation(),
                match.isMatchedOnCategory(),
                match.isMatchedOnEstablishmentType(),
                unlocked,
                hosteleroInterested,
                match.getDistributor().hasCatalogPdf(),
                match.getStatus() == MatchStatus.CONTACTED,
                rating == null ? RatingSummaryResponse.empty() : rating,
                unlocked ? myScore : null,
                includeContact && unlocked ? HostelryContactResponse.from(hostelry) : null,
                includeContact && match.getStatus() == MatchStatus.CONTACTED ? mail : null,
                report,
                showcase,
                otherProviders,
                unlocked ? match.getOutcome() : null
        );
    }

    public static PublicOpportunityResponse from(Match match, boolean includeContact) {
        return from(match, includeContact, RatingSummaryResponse.empty(), null, null, null);
    }

    public static PublicOpportunityResponse unlockedView(Match match, LeadUnlock ignored) {
        return from(match, true);
    }
}
