package com.platform.leads.dto;

import com.platform.matching.Match;
import com.platform.matching.MatchStatus;

import java.util.UUID;

public record ConnectedClientResponse(
        UUID matchId,
        String tradeName,
        String contactName,
        String city,
        String province,
        String coverageAreaName,
        MatchStatus status,
        boolean introductionSent
) {
    public static ConnectedClientResponse from(Match match) {
        return new ConnectedClientResponse(
                match.getId(),
                match.getHostelry().getTradeName(),
                match.getHostelry().getContactName(),
                match.getHostelry().getCity(),
                match.getHostelry().getProvince(),
                match.getCoverageArea() == null ? null : match.getCoverageArea().getName(),
                match.getStatus(),
                match.getStatus() == MatchStatus.CONTACTED
        );
    }
}
