package com.platform.auth;

import com.platform.analytics.AnalyticsEventType;
import com.platform.analytics.AnalyticsService;
import com.platform.common.api.DomainException;
import com.platform.distributors.Distributor;
import com.platform.distributors.DistributorRepository;
import com.platform.distributors.DistributorStatus;
import com.platform.hostelries.Hostelry;
import com.platform.hostelries.HostelryRepository;
import com.platform.hostelries.HostelryStatus;
import com.platform.users.User;
import com.platform.users.UserRepository;
import com.platform.users.UserStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class AccountService {

    private final UserRepository userRepository;
    private final HostelryRepository hostelryRepository;
    private final DistributorRepository distributorRepository;
    private final PasswordEncoder passwordEncoder;
    private final AnalyticsService analyticsService;
    private final AuthService authService;

    public AccountService(
            UserRepository userRepository,
            HostelryRepository hostelryRepository,
            DistributorRepository distributorRepository,
            PasswordEncoder passwordEncoder,
            AnalyticsService analyticsService,
            AuthService authService
    ) {
        this.userRepository = userRepository;
        this.hostelryRepository = hostelryRepository;
        this.distributorRepository = distributorRepository;
        this.passwordEncoder = passwordEncoder;
        this.analyticsService = analyticsService;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> export(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> DomainException.notFound("User not found"));
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", user.getId());
        payload.put("email", user.getEmail());
        payload.put("role", user.getRole().name());
        payload.put("status", user.getStatus().name());
        payload.put("gdprConsentAt", user.getGdprConsentAt());
        payload.put("createdAt", user.getCreatedAt());
        hostelryRepository.findByUserId(userId).ifPresent(hostelry -> payload.put("hostelry", Map.of(
                "id", hostelry.getId(),
                "tradeName", nullToEmpty(hostelry.getTradeName()),
                "city", nullToEmpty(hostelry.getCity()),
                "province", nullToEmpty(hostelry.getProvince()),
                "email", nullToEmpty(hostelry.getEmail()),
                "phone", nullToEmpty(hostelry.getPhone())
        )));
        distributorRepository.findByUserId(userId).ifPresent(distributor -> payload.put("distributor", Map.of(
                "id", distributor.getId(),
                "companyName", nullToEmpty(distributor.getCompanyName()),
                "city", nullToEmpty(distributor.getCity()),
                "email", nullToEmpty(distributor.getEmail()),
                "phone", nullToEmpty(distributor.getPhone())
        )));
        return payload;
    }

    @Transactional
    public void delete(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> DomainException.notFound("User not found"));
        Instant now = Instant.now();
        user.setEmail("deleted+" + user.getId() + "@invalid.local");
        user.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setStatus(UserStatus.SUSPENDED);
        user.setDeletedAt(now);
        authService.invalidateSessions(user);
        hostelryRepository.findByUserId(userId).ifPresent(this::scrubHostelry);
        distributorRepository.findByUserId(userId).ifPresent(this::scrubDistributor);
        analyticsService.record(AnalyticsEventType.ACCOUNT_DELETED, userId, userId);
    }

    private void scrubHostelry(Hostelry hostelry) {
        hostelry.setTradeName("Cuenta eliminada");
        hostelry.setLegalName(null);
        hostelry.setTaxId(null);
        hostelry.setAddress(null);
        hostelry.setContactName("Eliminado");
        hostelry.setPhone("000000000");
        hostelry.setEmail("deleted@invalid.local");
        hostelry.setBio(null);
        hostelry.setStatus(HostelryStatus.SUSPENDED);
    }

    private void scrubDistributor(Distributor distributor) {
        distributor.setCompanyName("Cuenta eliminada");
        distributor.setTaxId(null);
        distributor.setContactName("Eliminado");
        distributor.setPhone("000000000");
        distributor.setEmail("deleted@invalid.local");
        distributor.setAddress(null);
        distributor.setCommercialDescription(null);
        distributor.setAcceptingOpportunities(false);
        distributor.setStatus(DistributorStatus.SUSPENDED);
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
