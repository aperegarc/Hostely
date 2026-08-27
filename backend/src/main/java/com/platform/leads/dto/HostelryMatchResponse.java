package com.platform.leads.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.platform.matching.Match;
import com.platform.matching.MatchStatus;
import com.platform.needs.dto.NeedResponse;

import java.util.List;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record HostelryMatchResponse(
        UUID id,
        MatchStatus status,
        boolean interested,
        boolean connectionAccepted,
        List<NeedResponse> needs,
        DistributorPublicResponse distributor,
        Integer myScore
) {
    public static HostelryMatchResponse from(
            Match match,
            DistributorPublicResponse distributor,
            Integer myScore
    ) {
        boolean accepted = match.getStatus() == MatchStatus.UNLOCKED
                || match.getStatus() == MatchStatus.CONTACTED;
        return new HostelryMatchResponse(
                match.getId(),
                match.getStatus(),
                match.getStatus() != MatchStatus.OPEN,
                accepted,
                match.activeNeeds().stream().map(NeedResponse::from).toList(),
                distributor,
                accepted ? myScore : null
        );
    }
}
