package com.platform.coverage.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record UpsertCoverageRequest(
        @NotBlank String name,
        @NotNull @Valid GeoPolygonRequest polygon,
        @NotEmpty List<UUID> categoryIds
) {
}
