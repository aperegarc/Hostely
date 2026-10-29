package com.platform.needs.dto;

import com.platform.catalog.dto.CatalogItemResponse;
import com.platform.needs.MonthlySpend;
import com.platform.needs.Need;
import com.platform.needs.NeedStatus;
import com.platform.needs.NeedUrgency;
import com.platform.needs.SwitchReason;

import java.time.Instant;
import java.util.UUID;

public record NeedResponse(
        UUID id,
        CatalogItemResponse category,
        String title,
        String description,
        NeedStatus status,
        Instant expiresAt,
        NeedUrgency urgency,
        MonthlySpend monthlySpend,
        SwitchReason switchReason
) {
    public static NeedResponse from(Need need) {
        return new NeedResponse(
                need.getId(),
                CatalogItemResponse.from(need.getCategory()),
                need.getTitle(),
                need.getDescription(),
                need.getStatus(),
                need.getExpiresAt(),
                need.getUrgency(),
                need.getMonthlySpend(),
                need.getSwitchReason()
        );
    }
}
