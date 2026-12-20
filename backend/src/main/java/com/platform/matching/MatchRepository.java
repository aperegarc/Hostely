package com.platform.matching;

import com.platform.distributors.Distributor;
import com.platform.needs.NeedStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MatchRepository extends JpaRepository<Match, UUID> {

    List<Match> findByMatchedNeedsNeedId(UUID needId);

    List<Match> findByDistributorId(UUID distributorId);

    List<Match> findByDistributorOrderByCreatedAtDesc(Distributor distributor);

    List<Match> findByHostelryIdOrderByCreatedAtDesc(UUID hostelryId);

    Optional<Match> findByHostelryIdAndDistributorId(UUID hostelryId, UUID distributorId);

    Optional<Match> findByIdAndHostelryId(UUID id, UUID hostelryId);

    boolean existsByDistributorIdAndHostelryId(UUID distributorId, UUID hostelryId);

    boolean existsByDistributorIdAndHostelryIdAndStatusIn(
            UUID distributorId,
            UUID hostelryId,
            Collection<MatchStatus> statuses
    );

    List<Match> findByDistributorAndStatusInOrderByCreatedAtDesc(
            Distributor distributor,
            Collection<MatchStatus> statuses
    );

    /**
     * Distributors each hostelry is connected with (interest shown or accepted) on a still-active need.
     * Rows are {hostelryId, count}.
     */
    @Query("""
            SELECT m.hostelry.id, COUNT(m) FROM Match m
            WHERE m.hostelry.id IN :hostelryIds
              AND m.status IN :statuses
              AND EXISTS (
                  SELECT 1 FROM MatchNeed mn
                  WHERE mn.match = m AND mn.need.status = :needStatus
              )
            GROUP BY m.hostelry.id
            """)
    List<Object[]> countConnectionsByHostelry(
            @Param("hostelryIds") Collection<UUID> hostelryIds,
            @Param("statuses") Collection<MatchStatus> statuses,
            @Param("needStatus") NeedStatus needStatus
    );

    long countByOutcome(DealOutcome outcome);

    @Query("""
            SELECT m FROM Match m
            JOIN FETCH m.distributor d
            JOIN FETCH d.user
            JOIN FETCH m.hostelry h
            JOIN FETCH h.user
            WHERE m.status = :status
              AND m.interestReminderSentAt IS NULL
              AND m.updatedAt <= :cutoff
            """)
    List<Match> findInterestRemindersDue(
            @Param("status") MatchStatus status,
            @Param("cutoff") Instant cutoff
    );

    @Query("""
            SELECT DISTINCT m FROM Match m
            JOIN FETCH m.hostelry
            LEFT JOIN FETCH m.coverageArea
            WHERE m.distributor = :distributor
              AND m.id IN :ids
            """)
    List<Match> findWithHostelryByDistributorAndIdIn(
            @Param("distributor") Distributor distributor,
            @Param("ids") Collection<UUID> ids
    );

    @Query(value = """
            SELECT DISTINCT ON (d.id)
                   n.id  AS need_id,
                   d.id  AS distributor_id,
                   ca.id AS coverage_area_id
            FROM needs n
            JOIN hostelries h ON h.id = n.hostelry_id
            JOIN users hu ON hu.id = h.user_id AND hu.status = 'ACTIVE'
            JOIN coverage_areas ca ON ca.active = TRUE
             AND ST_Covers(ca.geom, h.location)
            JOIN coverage_area_categories cac
              ON cac.coverage_area_id = ca.id
             AND cac.category_id = n.category_id
            JOIN distributors d ON d.id = ca.distributor_id
              AND d.status = 'ACTIVE'
              AND d.accepting_opportunities = TRUE
            JOIN users du ON du.id = d.user_id AND du.status = 'ACTIVE' AND du.demo = hu.demo
            JOIN distributor_establishment_types det
              ON det.distributor_id = d.id
             AND det.establishment_type_id = h.establishment_type_id
            WHERE n.id = :needId
              AND n.status = 'ACTIVE'
              AND h.status = 'ACTIVE'
            ORDER BY d.id, ca.area_km2 ASC
            """, nativeQuery = true)
    List<Object[]> findCandidateRowsForNeed(@Param("needId") UUID needId);

    @Query(value = """
            SELECT DISTINCT ON (n.id)
                   n.id  AS need_id,
                   d.id  AS distributor_id,
                   ca.id AS coverage_area_id
            FROM distributors d
            JOIN users du ON du.id = d.user_id AND du.status = 'ACTIVE'
            JOIN coverage_areas ca ON ca.distributor_id = d.id AND ca.active = TRUE
            JOIN coverage_area_categories cac ON cac.coverage_area_id = ca.id
            JOIN needs n ON n.status = 'ACTIVE' AND n.category_id = cac.category_id
            JOIN hostelries h ON h.id = n.hostelry_id AND h.status = 'ACTIVE'
             AND ST_Covers(ca.geom, h.location)
            JOIN users hu ON hu.id = h.user_id AND hu.status = 'ACTIVE' AND hu.demo = du.demo
            JOIN distributor_establishment_types det
              ON det.distributor_id = d.id
             AND det.establishment_type_id = h.establishment_type_id
            WHERE d.id = :distributorId
              AND d.status = 'ACTIVE'
              AND d.accepting_opportunities = TRUE
            ORDER BY n.id, ca.area_km2 ASC
            """, nativeQuery = true)
    List<Object[]> findCandidateRowsForDistributor(@Param("distributorId") UUID distributorId);
}
