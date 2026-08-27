package com.platform.ratings;

import com.platform.analytics.AnalyticsEventType;
import com.platform.analytics.AnalyticsService;
import com.platform.common.api.DomainException;
import com.platform.matching.Match;
import com.platform.matching.MatchRepository;
import com.platform.matching.MatchStatus;
import com.platform.ratings.dto.RatingSummaryResponse;
import com.platform.users.User;
import com.platform.users.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class RatingService {

    private final RatingRepository ratingRepository;
    private final MatchRepository matchRepository;
    private final UserRepository userRepository;
    private final AnalyticsService analyticsService;

    public RatingService(
            RatingRepository ratingRepository,
            MatchRepository matchRepository,
            UserRepository userRepository,
            AnalyticsService analyticsService
    ) {
        this.ratingRepository = ratingRepository;
        this.matchRepository = matchRepository;
        this.userRepository = userRepository;
        this.analyticsService = analyticsService;
    }

    @Transactional(readOnly = true)
    public RatingSummaryResponse summary(RatingSubjectType type, UUID subjectId) {
        return summaries(type, List.of(subjectId)).getOrDefault(subjectId, RatingSummaryResponse.empty());
    }

    @Transactional(readOnly = true)
    public Map<UUID, RatingSummaryResponse> summaries(RatingSubjectType type, Collection<UUID> subjectIds) {
        if (subjectIds == null || subjectIds.isEmpty()) {
            return Map.of();
        }
        return ratingRepository.aggregateBySubjects(type, subjectIds).stream()
                .collect(Collectors.toMap(
                        RatingAggregateView::getSubjectId,
                        row -> RatingSummaryResponse.of(row.getAverage(), row.getTotal() == null ? 0 : row.getTotal())
                ));
    }

    @Transactional(readOnly = true)
    public Map<UUID, Integer> scoresByMatch(Collection<UUID> matchIds, UUID raterUserId) {
        if (matchIds == null || matchIds.isEmpty()) {
            return Map.of();
        }
        return ratingRepository.findScores(matchIds, raterUserId).stream()
                .filter(row -> row.getMatchId() != null && row.getScore() != null)
                .collect(Collectors.toMap(RatingScoreView::getMatchId, RatingScoreView::getScore));
    }

    @Transactional
    public void rate(UUID userId, UUID matchId, int score) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> DomainException.notFound("Match not found"));
        boolean hostelero = match.getHostelry().getUser().getId().equals(userId);
        boolean distributor = match.getDistributor().getUser().getId().equals(userId);
        if (!hostelero && !distributor) {
            throw DomainException.forbidden("Match does not belong to this user");
        }
        if (match.getStatus() != MatchStatus.UNLOCKED && match.getStatus() != MatchStatus.CONTACTED) {
            throw DomainException.unprocessable(
                    "CONNECTION_NOT_ACCEPTED",
                    "Rate only after the connection is accepted"
            );
        }
        User rater = userRepository.findById(userId)
                .orElseThrow(() -> DomainException.notFound("User not found"));
        Rating rating = ratingRepository.findByMatchIdAndRaterId(matchId, userId).orElseGet(Rating::new);
        boolean created = rating.getId() == null;
        rating.setMatch(match);
        rating.setRater(rater);
        if (hostelero) {
            rating.setSubjectType(RatingSubjectType.DISTRIBUTOR);
            rating.setSubjectId(match.getDistributor().getId());
        } else {
            rating.setSubjectType(RatingSubjectType.HOSTELRY);
            rating.setSubjectId(match.getHostelry().getId());
        }
        rating.setScore(score);
        ratingRepository.save(rating);
        if (created) {
            analyticsService.record(AnalyticsEventType.RATING_SUBMITTED, userId, match.getId());
        }
    }
}
