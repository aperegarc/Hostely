package com.platform.promotions.dto;

import com.platform.catalog.dto.CatalogItemResponse;

import java.time.Instant;
import java.util.UUID;

public record HostelryPromotionResponse(
        UUID id,
        String headline,
        String body,
        boolean hasImage,
        CatalogItemResponse category,
        String companyName,
        UUID distributorId,
        UUID matchId,
        boolean canRequestInterest,
        Instant endsAt
) {
}
