package com.platform.needs.dto;

import com.platform.needs.MonthlySpend;
import com.platform.needs.NeedUrgency;
import com.platform.needs.SwitchReason;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record UpsertNeedRequest(
        @NotNull UUID categoryId,
        String title,
        String description,
        Instant expiresAt,
        NeedUrgency urgency,
        MonthlySpend monthlySpend,
        SwitchReason switchReason
) {
    public UpsertNeedRequest(UUID categoryId, String title, String description, Instant expiresAt) {
        this(categoryId, title, description, expiresAt, null, null, null);
    }
}
