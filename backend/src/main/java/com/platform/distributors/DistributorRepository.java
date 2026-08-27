package com.platform.distributors;

import com.platform.users.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DistributorRepository extends JpaRepository<Distributor, UUID> {

    Optional<Distributor> findByUser(User user);

    Optional<Distributor> findByUserId(UUID userId);

    List<Distributor> findByUserIdIn(Collection<UUID> userIds);
}
