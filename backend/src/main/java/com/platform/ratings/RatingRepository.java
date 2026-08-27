package com.platform.ratings;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RatingRepository extends JpaRepository<Rating, UUID> {

    Optional<Rating> findByMatchIdAndRaterId(UUID matchId, UUID raterId);

    @Query("""
            select r.match.id as matchId, r.score as score
            from Rating r
            where r.match.id in :matchIds and r.rater.id = :raterId
            """)
    List<RatingScoreView> findScores(
            @Param("matchIds") Collection<UUID> matchIds,
            @Param("raterId") UUID raterId
    );

    @Query("""
            select r.subjectId as subjectId, avg(r.score) as average, count(r.id) as total
            from Rating r
            where r.subjectType = :type and r.subjectId in :ids
            group by r.subjectId
            """)
    List<RatingAggregateView> aggregateBySubjects(
            @Param("type") RatingSubjectType type,
            @Param("ids") Collection<UUID> ids
    );
}
