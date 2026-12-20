package com.platform.promotions;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PromotionRepository extends JpaRepository<Promotion, UUID> {

    List<Promotion> findByDistributorIdOrderByCreatedAtDesc(UUID distributorId);

    boolean existsByDistributorIdAndStatusAndEndsAtAfter(UUID distributorId, PromotionStatus status, Instant now);

    @Query("""
            SELECT COUNT(p) > 0 FROM Promotion p
            WHERE p.distributor.id = :distributorId
              AND p.status = :status
              AND p.startsAt <= :now
              AND p.endsAt > :now
            """)
    boolean hasLiveShowcase(
            @Param("distributorId") UUID distributorId,
            @Param("status") PromotionStatus status,
            @Param("now") Instant now
    );

    Optional<Promotion> findByIdAndDistributorId(UUID id, UUID distributorId);

    @Query(value = """
            SELECT p.id
            FROM promotions p
            JOIN distributors d ON d.id = p.distributor_id
            JOIN coverage_areas ca ON ca.distributor_id = d.id AND ca.active = TRUE
            JOIN hostelries h ON h.id = :hostelryId
            JOIN users du ON du.id = d.user_id
            JOIN users hu ON hu.id = h.user_id AND hu.demo = du.demo
            WHERE p.status = 'ACTIVE'
              AND p.starts_at <= :now
              AND p.ends_at > :now
              AND d.status = 'ACTIVE'
              AND d.accepting_opportunities = TRUE
              AND ST_Covers(ca.geom, h.location)
              AND (
                    p.category_id IS NULL
                    OR EXISTS (
                        SELECT 1 FROM coverage_area_categories cac
                        WHERE cac.coverage_area_id = ca.id
                          AND cac.category_id = p.category_id
                    )
              )
            GROUP BY p.id
            ORDER BY MAX(p.created_at) DESC
            """, nativeQuery = true)
    List<UUID> findLiveIdsForHostelry(@Param("hostelryId") UUID hostelryId, @Param("now") Instant now);
}
