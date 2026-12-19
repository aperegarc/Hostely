package com.platform.coverage.dto;

import com.platform.catalog.dto.CatalogItemResponse;
import com.platform.coverage.CoverageArea;
import org.locationtech.jts.geom.Coordinate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public record CoverageAreaResponse(
        UUID id,
        String name,
        boolean active,
        double areaKm2,
        List<CatalogItemResponse> categories,
        GeoPolygonRequest polygon,
        List<String> warnings
) {
    public static CoverageAreaResponse from(CoverageArea area, List<String> warnings) {
        return new CoverageAreaResponse(
                area.getId(),
                area.getName(),
                area.isActive(),
                area.getAreaKm2(),
                area.getCategories().stream()
                        .map(CatalogItemResponse::from)
                        .sorted(Comparator.comparing(CatalogItemResponse::name))
                        .toList(),
                toGeoJson(area),
                warnings == null ? List.of() : warnings
        );
    }

    public static CoverageAreaResponse from(CoverageArea area) {
        return from(area, List.of());
    }

    private static GeoPolygonRequest toGeoJson(CoverageArea area) {
        Coordinate[] coords = area.getGeom().getExteriorRing().getCoordinates();
        List<List<Double>> ring = new ArrayList<>();
        for (Coordinate coordinate : coords) {
            ring.add(List.of(coordinate.getX(), coordinate.getY()));
        }
        return new GeoPolygonRequest("Polygon", List.of(ring));
    }
}
