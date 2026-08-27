package com.platform.needs.dto;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record UpsertNeedRequest(
        @NotNull UUID categoryId,
        String title,
        String description,
        Instant expiresAt
) {
}
