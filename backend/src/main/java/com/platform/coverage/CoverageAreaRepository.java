package com.platform.coverage;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface CoverageAreaRepository extends JpaRepository<CoverageArea, UUID> {

    List<CoverageArea> findByDistributorIdOrderByNameAsc(UUID distributorId);

    List<CoverageArea> findByDistributorIdAndActiveTrue(UUID distributorId);

    @Query(value = """
            SELECT ST_Area(ST_SetSRID(ST_GeomFromText(:wkt), 4326)::geography) / 1000000.0
            """, nativeQuery = true)
    Double areaKm2(@Param("wkt") String wkt);

    @Query(value = """
            SELECT ca.name
            FROM coverage_areas ca
            WHERE ca.distributor_id = :distributorId
              AND ca.id <> :excludeId
              AND ST_Intersects(ca.geom, ST_SetSRID(ST_GeomFromText(:wkt), 4326))
            """, nativeQuery = true)
    List<String> overlappingNames(
            @Param("distributorId") UUID distributorId,
            @Param("excludeId") UUID excludeId,
            @Param("wkt") String wkt
    );
}
