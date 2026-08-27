package com.platform.leads;

import com.platform.matching.Match;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface LeadUnlockRepository extends JpaRepository<LeadUnlock, UUID> {

    Optional<LeadUnlock> findByMatch(Match match);

    boolean existsByMatch(Match match);
}
