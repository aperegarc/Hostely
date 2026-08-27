package com.platform.ratings.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SubmitRatingRequest(
        @NotNull @Min(1) @Max(5) Integer score
) {
}
