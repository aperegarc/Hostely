package com.platform.needs.dto;

import com.platform.needs.DeliveryFrequency;
import com.platform.needs.MonthlySpend;
import com.platform.needs.NeedUrgency;
import com.platform.needs.SwitchReason;
import com.platform.needs.VolumeUnit;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public record UpsertNeedRequest(
        @NotNull UUID categoryId,
        String title,
        String description,
        Instant expiresAt,
        NeedUrgency urgency,
        MonthlySpend monthlySpend,
        SwitchReason switchReason,
        @Min(1) @Max(100000) Integer volumeAmount,
        VolumeUnit volumeUnit,
        DeliveryFrequency deliveryFrequency,
        @Size(max = 300) String products
) {
    public UpsertNeedRequest(UUID categoryId, String title, String description, Instant expiresAt) {
        this(categoryId, title, description, expiresAt, null, null, null, null, null, null, null);
    }
}
