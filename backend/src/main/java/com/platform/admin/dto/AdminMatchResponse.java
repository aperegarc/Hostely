package com.platform.admin.dto;

import com.platform.matching.Match;
import com.platform.matching.MatchStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AdminMatchResponse(
        UUID id,
        MatchStatus status,
        Instant createdAt,
        UUID hostelryId,
        String hostelryName,
        String hostelryCity,
        String hosteleroEmail,
        UUID distributorId,
        String distributorName,
        String distributorCity,
        String distributorEmail,
        List<String> needs
) {
    public static AdminMatchResponse from(Match match) {
        var hostelry = match.getHostelry();
        var distributor = match.getDistributor();
        List<String> needs = match.getMatchedNeeds().stream()
                .map(item -> {
                    var need = item.getNeed();
                    return need.getTitle() == null || need.getTitle().isBlank()
                            ? need.getCategory().getName()
                            : need.getTitle();
                })
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
        return new AdminMatchResponse(
                match.getId(),
                match.getStatus(),
                match.getCreatedAt(),
                hostelry.getId(),
                hostelry.getTradeName(),
                hostelry.getCity(),
                hostelry.getUser().getEmail(),
                distributor.getId(),
                distributor.getCompanyName(),
                distributor.getCity(),
                distributor.getEmail(),
                needs
        );
    }
}
