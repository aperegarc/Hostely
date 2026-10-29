package com.platform.needs;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface NeedRepository extends JpaRepository<Need, UUID> {

    List<Need> findByHostelryIdOrderByCreatedAtDesc(UUID hostelryId);

    List<Need> findByStatus(NeedStatus status);

    List<Need> findByStatusAndExpiresAtLessThanEqual(NeedStatus status, Instant cutoff);
}
