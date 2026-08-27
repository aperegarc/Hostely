package com.platform.hostelries;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HostelryPhotoRepository extends JpaRepository<HostelryPhoto, UUID> {

    List<HostelryPhoto> findByHostelryIdOrderBySortOrderAscCreatedAtAsc(UUID hostelryId);

    long countByHostelryId(UUID hostelryId);

    Optional<HostelryPhoto> findByIdAndHostelryId(UUID id, UUID hostelryId);
}
