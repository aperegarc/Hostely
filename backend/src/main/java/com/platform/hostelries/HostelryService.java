package com.platform.hostelries;

import com.platform.analytics.AnalyticsEventType;
import com.platform.analytics.AnalyticsService;
import com.platform.catalog.EstablishmentType;
import com.platform.catalog.EstablishmentTypeRepository;
import com.platform.common.api.DomainException;
import com.platform.common.geo.GeoFactory;
import com.platform.common.geo.LaunchRegion;
import com.platform.hostelries.dto.HostelryResponse;
import com.platform.hostelries.dto.HostelryShowcaseResponse;
import com.platform.hostelries.dto.UpsertHostelryRequest;
import com.platform.users.Role;
import com.platform.users.User;
import com.platform.users.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class HostelryService {

    private final HostelryRepository hostelryRepository;
    private final HostelryPhotoRepository hostelryPhotoRepository;
    private final UserRepository userRepository;
    private final EstablishmentTypeRepository establishmentTypeRepository;
    private final AnalyticsService analyticsService;
    private final LaunchRegion launchRegion;

    public HostelryService(
            HostelryRepository hostelryRepository,
            HostelryPhotoRepository hostelryPhotoRepository,
            UserRepository userRepository,
            EstablishmentTypeRepository establishmentTypeRepository,
            AnalyticsService analyticsService,
            LaunchRegion launchRegion
    ) {
        this.hostelryRepository = hostelryRepository;
        this.hostelryPhotoRepository = hostelryPhotoRepository;
        this.userRepository = userRepository;
        this.establishmentTypeRepository = establishmentTypeRepository;
        this.analyticsService = analyticsService;
        this.launchRegion = launchRegion;
    }

    @Transactional(readOnly = true)
    public HostelryResponse getMine(UUID userId) {
        Hostelry hostelry = requireMine(userId);
        return HostelryResponse.from(hostelry, photoIds(hostelry.getId()));
    }

    @Transactional
    public HostelryResponse upsertMine(UUID userId, UpsertHostelryRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> DomainException.notFound("User not found"));
        if (user.getRole() != Role.HOSTELER) {
            throw DomainException.forbidden("Solo las cuentas de hostelero tienen ficha de local");
        }
        EstablishmentType type = establishmentTypeRepository.findById(request.establishmentTypeId())
                .filter(EstablishmentType::isActive)
                .orElseThrow(() -> DomainException.badRequest("Ese tipo de establecimiento no existe"));
        launchRegion.assertPoint(request.latitude(), request.longitude());

        boolean created = false;
        Hostelry hostelry = hostelryRepository.findByUserId(userId).orElseGet(Hostelry::new);
        if (hostelry.getId() == null) {
            hostelry.setUser(user);
            created = true;
            hostelry.setStatus(HostelryStatus.ACTIVE);
        }
        hostelry.setTradeName(request.tradeName().trim());
        hostelry.setLegalName(blankToNull(request.legalName()));
        hostelry.setTaxId(blankToNull(request.taxId()));
        hostelry.setEstablishmentType(type);
        hostelry.setLocation(GeoFactory.point(request.latitude(), request.longitude()));
        hostelry.setAddress(blankToNull(request.address()));
        hostelry.setCity(request.city().trim());
        hostelry.setProvince(request.province().trim());
        hostelry.setContactName(request.contactName().trim());
        hostelry.setPhone(request.phone().trim());
        hostelry.setEmail(request.email().trim());
        hostelry.setBio(blankToNull(request.bio()));
        hostelryRepository.save(hostelry);
        if (created) {
            analyticsService.record(AnalyticsEventType.BUSINESS_CREATED, userId, hostelry.getId());
        }
        return HostelryResponse.from(hostelry, photoIds(hostelry.getId()));
    }

    public List<UUID> photoIds(UUID hostelryId) {
        return hostelryPhotoRepository.findByHostelryIdOrderBySortOrderAscCreatedAtAsc(hostelryId).stream()
                .map(HostelryPhoto::getId)
                .toList();
    }

    public HostelryShowcaseResponse showcase(Hostelry hostelry) {
        return new HostelryShowcaseResponse(
                hostelry.getBio(),
                hostelry.hasAvatar(),
                hostelry.hasCover(),
                photoIds(hostelry.getId())
        );
    }

    public Hostelry requireMine(UUID userId) {
        return hostelryRepository.findByUserId(userId)
                .orElseThrow(() -> DomainException.notFound("Hostelry profile not found"));
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
