package com.platform.ratings;

import java.util.UUID;

public interface RatingScoreView {

    UUID getMatchId();

    Integer getScore();
}
