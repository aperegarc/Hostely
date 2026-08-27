package com.platform.ratings;

import java.util.UUID;

public interface RatingAggregateView {

    UUID getSubjectId();

    Double getAverage();

    Long getTotal();
}
