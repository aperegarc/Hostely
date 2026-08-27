package com.platform.hostelries;

import com.platform.users.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HostelryRepository extends JpaRepository<Hostelry, UUID> {

    Optional<Hostelry> findByUser(User user);

    Optional<Hostelry> findByUserId(UUID userId);

    List<Hostelry> findByUserIdIn(Collection<UUID> userIds);

    boolean existsByUserId(UUID userId);
}
