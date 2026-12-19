package com.platform.coverage;

import com.platform.analytics.AnalyticsEventType;
import com.platform.analytics.AnalyticsService;
import com.platform.catalog.Category;
import com.platform.catalog.CategoryRepository;
import com.platform.common.api.DomainException;
import com.platform.coverage.dto.CoverageAreaResponse;
import com.platform.coverage.dto.UpsertCoverageRequest;
import com.platform.distributors.Distributor;
import com.platform.distributors.DistributorService;
import com.platform.matching.MatchingService;
import org.locationtech.jts.geom.Polygon;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CoverageService {

    private final CoverageAreaRepository coverageAreaRepository;
    private final CoverageGeometryValidator validator;
    private final DistributorService distributorService;
    private final CategoryRepository categoryRepository;
    private final MatchingService matchingService;
    private final AnalyticsService analyticsService;

    public CoverageService(
            CoverageAreaRepository coverageAreaRepository,
            CoverageGeometryValidator validator,
            DistributorService distributorService,
            CategoryRepository categoryRepository,
            MatchingService matchingService,
            AnalyticsService analyticsService
    ) {
        this.coverageAreaRepository = coverageAreaRepository;
        this.validator = validator;
        this.distributorService = distributorService;
        this.categoryRepository = categoryRepository;
        this.matchingService = matchingService;
        this.analyticsService = analyticsService;
    }

    @Transactional(readOnly = true)
    public List<CoverageAreaResponse> listMine(UUID userId) {
        Distributor distributor = distributorService.requireMine(userId);
        return coverageAreaRepository.findByDistributorIdOrderByNameAsc(distributor.getId()).stream()
                .map(CoverageAreaResponse::from)
                .toList();
    }

    @Transactional
    public CoverageAreaResponse create(UUID userId, UpsertCoverageRequest request) {
        Distributor distributor = distributorService.requireMine(userId);
        CoverageArea area = new CoverageArea();
        area.setDistributor(distributor);
        List<String> warnings = applyGeometry(area, request, null);
        applyCategories(distributor, area, request.categoryIds());
        area.setActive(true);
        coverageAreaRepository.save(area);
        analyticsService.record(AnalyticsEventType.DISTRIBUTOR_COVERAGE_CREATED, userId, area.getId());
        matchingService.recomputeForDistributor(distributor.getId());
        return CoverageAreaResponse.from(area, warnings);
    }

    @Transactional
    public CoverageAreaResponse update(UUID userId, UUID areaId, UpsertCoverageRequest request) {
        CoverageArea area = requireOwned(userId, areaId);
        List<String> warnings = applyGeometry(area, request, area.getId());
        applyCategories(area.getDistributor(), area, request.categoryIds());
        coverageAreaRepository.save(area);
        matchingService.recomputeForDistributor(area.getDistributor().getId());
        return CoverageAreaResponse.from(area, warnings);
    }

    @Transactional
    public void delete(UUID userId, UUID areaId) {
        CoverageArea area = requireOwned(userId, areaId);
        UUID distributorId = area.getDistributor().getId();
        coverageAreaRepository.delete(area);
        matchingService.recomputeForDistributor(distributorId);
    }

    @Transactional
    public CoverageAreaResponse activate(UUID userId, UUID areaId, boolean active) {
        CoverageArea area = requireOwned(userId, areaId);
        area.setActive(active);
        coverageAreaRepository.save(area);
        matchingService.recomputeForDistributor(area.getDistributor().getId());
        return CoverageAreaResponse.from(area);
    }

    private void applyCategories(Distributor distributor, CoverageArea area, List<UUID> categoryIds) {
        if (distributor.getCategories().isEmpty()) {
            throw DomainException.unprocessable(
                    "CATALOG_CATEGORIES_REQUIRED",
                    "Define what you sell in your shop window before assigning categories to a zone"
            );
        }
        Set<UUID> catalogIds = distributor.getCategories().stream()
                .map(Category::getId)
                .collect(Collectors.toSet());
        List<UUID> requested = categoryIds.stream().distinct().toList();
        if (requested.stream().anyMatch(id -> !catalogIds.contains(id))) {
            throw DomainException.unprocessable(
                    "CATEGORY_NOT_IN_CATALOG",
                    "Zone categories must be a subset of what you sell"
            );
        }
        List<Category> categories = categoryRepository.findAllById(requested);
        if (categories.size() != requested.size() || categories.stream().anyMatch(c -> !c.isActive())) {
            throw DomainException.badRequest("Alguna categoría no es válida");
        }
        area.getCategories().clear();
        area.getCategories().addAll(new HashSet<>(categories));
    }

    private List<String> applyGeometry(CoverageArea area, UpsertCoverageRequest request, UUID excludeId) {
        Polygon polygon = validator.toPolygon(request.polygon());
        validator.assertLaunchRegion(polygon);
        String wkt = validator.toWkt(polygon);
        Double areaKm2 = coverageAreaRepository.areaKm2(wkt);
        if (areaKm2 == null) {
            throw DomainException.unprocessable("INVALID_GEOMETRY", "Could not measure polygon area");
        }
        validator.assertArea(areaKm2);
        List<String> warnings = new ArrayList<>();
        if (areaKm2 > CoverageGeometryValidator.WARN_KM2) {
            warnings.add("Coverage area is very large (" + Math.round(areaKm2) + " km²). Confirm this is intentional.");
        }
        UUID overlapExclude = excludeId == null ? new UUID(0, 0) : excludeId;
        List<String> overlaps = coverageAreaRepository.overlappingNames(
                area.getDistributor().getId(),
                overlapExclude,
                wkt
        );
        if (!overlaps.isEmpty()) {
            warnings.add("Overlaps existing zones: " + String.join(", ", overlaps));
        }
        area.setName(request.name().trim());
        area.setGeom(polygon);
        area.setAreaKm2(areaKm2);
        return warnings;
    }

    private CoverageArea requireOwned(UUID userId, UUID areaId) {
        Distributor distributor = distributorService.requireMine(userId);
        CoverageArea area = coverageAreaRepository.findById(areaId)
                .orElseThrow(() -> DomainException.notFound("Coverage area not found"));
        if (!area.getDistributor().getId().equals(distributor.getId())) {
            throw DomainException.forbidden("No puedes cambiar la zona de otro distribuidor");
        }
        return area;
    }
}
