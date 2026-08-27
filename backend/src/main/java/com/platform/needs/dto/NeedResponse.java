package com.platform.needs.dto;

import com.platform.catalog.dto.CatalogItemResponse;
import com.platform.needs.Need;
import com.platform.needs.NeedStatus;

import java.time.Instant;
import java.util.UUID;

public record NeedResponse(
        UUID id,
        CatalogItemResponse category,
        String title,
        String description,
        NeedStatus status,
        Instant expiresAt
) {
    public static NeedResponse from(Need need) {
        return new NeedResponse(
                need.getId(),
                CatalogItemResponse.from(need.getCategory()),
                need.getTitle(),
                need.getDescription(),
                need.getStatus(),
                need.getExpiresAt()
        );
    }
}
