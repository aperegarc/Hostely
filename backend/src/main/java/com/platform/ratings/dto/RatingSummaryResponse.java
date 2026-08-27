package com.platform.ratings.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record RatingSummaryResponse(Double average, int count) {

    public static RatingSummaryResponse empty() {
        return new RatingSummaryResponse(null, 0);
    }

    public static RatingSummaryResponse of(Double average, long count) {
        if (count <= 0 || average == null) {
            return empty();
        }
        double rounded = BigDecimal.valueOf(average).setScale(1, RoundingMode.HALF_UP).doubleValue();
        return new RatingSummaryResponse(rounded, (int) count);
    }
}
