package com.platform.reports;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HostelryReportRepository extends JpaRepository<HostelryReport, UUID> {

    Optional<HostelryReport> findByMatchId(UUID matchId);

    @EntityGraph(attributePaths = { "match" })
    List<HostelryReport> findByMatchIdIn(Collection<UUID> matchIds);

    @EntityGraph(attributePaths = { "match", "hostelry", "distributor", "unlock" })
    List<HostelryReport> findAllByOrderByCreatedAtDesc();

    boolean existsByMatchId(UUID matchId);

    long countByStatus(HostelryReportStatus status);
}
