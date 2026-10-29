package com.platform.credits.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record GrantCreditsRequest(
        @NotNull UUID distributorId,
        @Min(1) @Max(500) int amount,
        String reason
) {
}
