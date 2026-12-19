package com.platform.coverage.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record GeoPolygonRequest(
        @NotNull String type,
        @NotEmpty List<List<List<Double>>> coordinates
) {
}
