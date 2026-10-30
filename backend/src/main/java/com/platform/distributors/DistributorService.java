package com.platform.distributors;

import com.platform.analytics.AnalyticsEventType;
import com.platform.analytics.AnalyticsService;
import com.platform.catalog.Category;
import com.platform.catalog.CategoryRepository;
import com.platform.catalog.EstablishmentType;
import com.platform.catalog.EstablishmentTypeRepository;
import com.platform.common.api.DomainException;
import com.platform.coverage.CoverageArea;
import com.platform.coverage.CoverageAreaRepository;
import com.platform.distributors.dto.DistributorResponse;
import com.platform.distributors.dto.UpsertDistributorRequest;
import com.platform.matching.MatchingService;
import com.platform.users.Role;
import com.platform.users.User;
import com.platform.users.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class DistributorService {

    private final DistributorRepository distributorRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final EstablishmentTypeRepository establishmentTypeRepository;
    private final CoverageAreaRepository coverageAreaRepository;
    private final MatchingService matchingService;
    private final AnalyticsService analyticsService;
    private final ApplicationEventPublisher eventPublisher;

    public DistributorService(
            DistributorRepository distributorRepository,
            UserRepository userRepository,
            CategoryRepository categoryRepository,
            EstablishmentTypeRepository establishmentTypeRepository,
            CoverageAreaRepository coverageAreaRepository,
            MatchingService matchingService,
            AnalyticsService analyticsService,
            ApplicationEventPublisher eventPublisher
    ) {
        this.distributorRepository = distributorRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.establishmentTypeRepository = establishmentTypeRepository;
        this.coverageAreaRepository = coverageAreaRepository;
        this.matchingService = matchingService;
        this.analyticsService = analyticsService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public DistributorResponse getMine(UUID userId) {
        return DistributorResponse.from(requireMine(userId));
    }

    @Transactional
    public DistributorResponse upsertMine(UUID userId, UpsertDistributorRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> DomainException.notFound("User not found"));
        if (user.getRole() != Role.DISTRIBUTOR) {
            throw DomainException.forbidden("Solo las cuentas de distribuidor tienen escaparate");
        }
        List<Category> categories = categoryRepository.findAllById(request.categoryIds());
        if (categories.size() != request.categoryIds().size() || categories.stream().anyMatch(c -> !c.isActive())) {
            throw DomainException.badRequest("Alguna categoría no es válida");
        }
        List<EstablishmentType> types = establishmentTypeRepository.findAllById(request.establishmentTypeIds());
        if (types.size() != request.establishmentTypeIds().size() || types.stream().anyMatch(t -> !t.isActive())) {
            throw DomainException.badRequest("Algún tipo de establecimiento no es válido");
        }

        boolean created = false;
        Distributor distributor = distributorRepository.findByUserId(userId).orElseGet(Distributor::new);
        if (distributor.getId() == null) {
            distributor.setUser(user);
            created = true;
            distributor.setStatus(DistributorStatus.ACTIVE);
        }
        distributor.setCompanyName(request.companyName().trim());
        distributor.setTaxId(blankToNull(request.taxId()));
        distributor.setContactName(request.contactName().trim());
        distributor.setPhone(request.phone().trim());
        distributor.setEmail(request.email().trim());
        distributor.setAddress(blankToNull(request.address()));
        distributor.setCity(blankToNull(request.city()));
        distributor.setProvince(blankToNull(request.province()));
        distributor.setAcceptingOpportunities(Boolean.TRUE.equals(request.acceptingOpportunities()));
        distributor.setCommercialDescription(blankToNull(request.commercialDescription()));
        distributor.setDeliveryDays(request.deliveryDays());
        distributor.setMinOrderEuros(request.minOrderEuros());
        distributor.setLeadTime(request.leadTime());
        if (request.catalogPdfPublic() != null) {
            distributor.setCatalogPdfPublic(request.catalogPdfPublic());
        }
        distributor.getCategories().clear();
        distributor.getCategories().addAll(new HashSet<>(categories));
        distributor.getEstablishmentTypes().clear();
        distributor.getEstablishmentTypes().addAll(new HashSet<>(types));
        pruneZoneCategories(distributor);
        distributorRepository.save(distributor);
        if (created) {
            analyticsService.record(AnalyticsEventType.BUSINESS_CREATED, userId, distributor.getId());
            eventPublisher.publishEvent(new DistributorCreatedEvent(distributor));
        }
        matchingService.recomputeForDistributor(distributor.getId());
        return DistributorResponse.from(distributor);
    }

    public Distributor requireMine(UUID userId) {
        return distributorRepository.findByUserId(userId)
                .orElseThrow(() -> DomainException.notFound("Distributor profile not found"));
    }

    private void pruneZoneCategories(Distributor distributor) {
        if (distributor.getId() == null) {
            return;
        }
        Set<UUID> catalogIds = distributor.getCategories().stream()
                .map(Category::getId)
                .collect(Collectors.toSet());
        for (CoverageArea area : coverageAreaRepository.findByDistributorIdOrderByNameAsc(distributor.getId())) {
            area.getCategories().removeIf(category -> !catalogIds.contains(category.getId()));
        }
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
