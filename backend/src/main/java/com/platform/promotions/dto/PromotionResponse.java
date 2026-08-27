package com.platform.promotions.dto;

import com.platform.catalog.dto.CatalogItemResponse;
import com.platform.promotions.Promotion;
import com.platform.promotions.PromotionStatus;

import java.time.Instant;
import java.util.UUID;

public record PromotionResponse(
        UUID id,
        String headline,
        String body,
        boolean hasImage,
        CatalogItemResponse category,
        PromotionStatus status,
        Instant startsAt,
        Instant endsAt,
        int creditsSpent,
        boolean live
) {
    public static PromotionResponse from(Promotion promotion, Instant now) {
        return new PromotionResponse(
                promotion.getId(),
                promotion.getHeadline(),
                promotion.getBody(),
                promotion.hasImage(),
                promotion.getCategory() == null ? null : CatalogItemResponse.from(promotion.getCategory()),
                promotion.getStatus(),
                promotion.getStartsAt(),
                promotion.getEndsAt(),
                promotion.getCreditsSpent(),
                promotion.isLive(now)
        );
    }
}
