package com.platform.leads;

import com.platform.distributors.Distributor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MailingGroupRepository extends JpaRepository<MailingGroup, UUID> {

    List<MailingGroup> findByDistributorOrderByNameAsc(Distributor distributor);

    boolean existsByDistributorAndNameIgnoreCase(Distributor distributor, String name);

    boolean existsByDistributorAndNameIgnoreCaseAndIdNot(Distributor distributor, String name, UUID id);

    @Query("""
            SELECT DISTINCT g FROM MailingGroup g
            LEFT JOIN FETCH g.members m
            LEFT JOIN FETCH m.hostelry
            LEFT JOIN FETCH m.coverageArea
            WHERE g.distributor = :distributor
            """)
    List<MailingGroup> findWithMembersByDistributor(@Param("distributor") Distributor distributor);

    @Query("""
            SELECT g FROM MailingGroup g
            LEFT JOIN FETCH g.members m
            LEFT JOIN FETCH m.hostelry
            LEFT JOIN FETCH m.coverageArea
            WHERE g.id = :id AND g.distributor = :distributor
            """)
    Optional<MailingGroup> findWithMembersByIdAndDistributor(
            @Param("id") UUID id,
            @Param("distributor") Distributor distributor
    );
}
