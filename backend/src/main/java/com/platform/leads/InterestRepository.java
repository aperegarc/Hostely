package com.platform.leads;

import com.platform.matching.Match;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface InterestRepository extends JpaRepository<Interest, UUID> {

    Optional<Interest> findByMatch(Match match);

    boolean existsByMatch(Match match);
}
