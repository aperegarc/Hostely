package com.platform.credits.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record GrantCreditsRequest(
        @NotNull UUID distributorId,
        @Min(1) int amount,
        String reason
) {
}
