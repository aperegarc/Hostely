package com.platform.admin;

import com.platform.admin.dto.AdminMatchResponse;
import com.platform.admin.dto.AdminNeedResponse;
import com.platform.admin.dto.AdminUserResponse;
import com.platform.admin.dto.CatalogWriteRequest;
import com.platform.admin.dto.FunnelResponse;
import com.platform.analytics.AnalyticsEventRepository;
import com.platform.analytics.AnalyticsEventType;
import com.platform.catalog.Category;
import com.platform.catalog.CategoryRepository;
import com.platform.catalog.EstablishmentType;
import com.platform.catalog.EstablishmentTypeRepository;
import com.platform.catalog.dto.CatalogItemResponse;
import com.platform.auth.AuthService;
import com.platform.common.api.DomainException;
import com.platform.common.security.CurrentUser;
import com.platform.credits.CreditService;
import com.platform.credits.CreditTransactionRepository;
import com.platform.credits.dto.CreditTransactionResponse;
import com.platform.credits.dto.GrantCreditsRequest;
import com.platform.credits.dto.WalletResponse;
import com.platform.distributors.Distributor;
import com.platform.distributors.DistributorRepository;
import com.platform.distributors.DistributorStatus;
import com.platform.distributors.dto.DistributorResponse;
import com.platform.hostelries.Hostelry;
import com.platform.hostelries.HostelryRepository;
import com.platform.hostelries.HostelryStatus;
import com.platform.hostelries.dto.HostelryResponse;
import com.platform.leads.LeadUnlock;
import com.platform.leads.LeadUnlockRepository;
import com.platform.matching.DealOutcome;
import com.platform.matching.MatchRepository;
import com.platform.needs.NeedRepository;
import com.platform.users.User;
import com.platform.users.UserRepository;
import com.platform.users.UserStatus;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@Transactional
public class AdminController {

    private final UserRepository userRepository;
    private final HostelryRepository hostelryRepository;
    private final DistributorRepository distributorRepository;
    private final NeedRepository needRepository;
    private final MatchRepository matchRepository;
    private final LeadUnlockRepository leadUnlockRepository;
    private final CreditTransactionRepository creditTransactionRepository;
    private final CategoryRepository categoryRepository;
    private final EstablishmentTypeRepository establishmentTypeRepository;
    private final CreditService creditService;
    private final AuthService authService;
    private final CurrentUser currentUser;
    private final AnalyticsEventRepository analyticsEventRepository;

    public AdminController(
            UserRepository userRepository,
            HostelryRepository hostelryRepository,
            DistributorRepository distributorRepository,
            NeedRepository needRepository,
            MatchRepository matchRepository,
            LeadUnlockRepository leadUnlockRepository,
            CreditTransactionRepository creditTransactionRepository,
            CategoryRepository categoryRepository,
            EstablishmentTypeRepository establishmentTypeRepository,
            CreditService creditService,
            AuthService authService,
            CurrentUser currentUser,
            AnalyticsEventRepository analyticsEventRepository
    ) {
        this.userRepository = userRepository;
        this.hostelryRepository = hostelryRepository;
        this.distributorRepository = distributorRepository;
        this.needRepository = needRepository;
        this.matchRepository = matchRepository;
        this.leadUnlockRepository = leadUnlockRepository;
        this.creditTransactionRepository = creditTransactionRepository;
        this.categoryRepository = categoryRepository;
        this.establishmentTypeRepository = establishmentTypeRepository;
        this.creditService = creditService;
        this.authService = authService;
        this.currentUser = currentUser;
        this.analyticsEventRepository = analyticsEventRepository;
    }

    @GetMapping("/funnel")
    public FunnelResponse funnel() {
        return new FunnelResponse(
                analyticsEventRepository.countByEventType(AnalyticsEventType.USER_REGISTERED),
                analyticsEventRepository.countByEventType(AnalyticsEventType.BUSINESS_CREATED),
                analyticsEventRepository.countByEventType(AnalyticsEventType.NEED_CREATED),
                analyticsEventRepository.countByEventType(AnalyticsEventType.DISTRIBUTOR_COVERAGE_CREATED),
                analyticsEventRepository.countByEventType(AnalyticsEventType.MATCH_CREATED),
                analyticsEventRepository.countByEventType(AnalyticsEventType.INTEREST_CREATED),
                analyticsEventRepository.countByEventType(AnalyticsEventType.LEAD_UNLOCKED),
                analyticsEventRepository.countByEventType(AnalyticsEventType.CREDITS_PURCHASED),
                analyticsEventRepository.countByEventType(AnalyticsEventType.DISTRIBUTOR_INVITED),
                analyticsEventRepository.countByEventType(AnalyticsEventType.INTEREST_REMINDED),
                matchRepository.countByOutcome(DealOutcome.WON),
                matchRepository.countByOutcome(DealOutcome.LOST),
                analyticsEventRepository.countByEventType(AnalyticsEventType.INTEREST_LIMIT_REACHED)
        );
    }

    @GetMapping("/users")
    public Page<AdminUserResponse> users(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        var pageable = pageRequest(page, size);
        Map<UUID, Hostelry> hostelries = new HashMap<>();
        Map<UUID, Distributor> distributors = new HashMap<>();
        Page<User> users = userRepository.findAll(pageable);
        var userIds = users.getContent().stream().map(User::getId).toList();
        hostelryRepository.findByUserIdIn(userIds).forEach(item -> hostelries.put(item.getUser().getId(), item));
        distributorRepository.findByUserIdIn(userIds).forEach(item -> distributors.put(item.getUser().getId(), item));
        return users.map(user -> AdminUserResponse.from(
                        user,
                        hostelries.get(user.getId()),
                        distributors.get(user.getId())
                ));
    }

    @PostMapping("/users/{id}/suspend")
    public AdminUserResponse suspend(@PathVariable UUID id) {
        return setStatus(id, UserStatus.SUSPENDED);
    }

    @PostMapping("/users/{id}/activate")
    public AdminUserResponse activate(@PathVariable UUID id) {
        return setStatus(id, UserStatus.ACTIVE);
    }

    @GetMapping("/hostelries")
    public List<HostelryResponse> hostelries(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size
    ) {
        return hostelryRepository.findAll(pageRequest(page, size)).map(HostelryResponse::from).getContent();
    }

    @PostMapping("/hostelries/{id}/suspend")
    public HostelryResponse suspendHostelry(@PathVariable UUID id) {
        Hostelry hostelry = hostelryRepository.findById(id)
                .orElseThrow(() -> DomainException.notFound("Hostelry not found"));
        hostelry.setStatus(HostelryStatus.SUSPENDED);
        User owner = hostelry.getUser();
        owner.setStatus(UserStatus.SUSPENDED);
        authService.invalidateSessions(owner);
        return HostelryResponse.from(hostelryRepository.save(hostelry));
    }

    @GetMapping("/distributors")
    public List<DistributorResponse> distributors(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size
    ) {
        return distributorRepository.findAll(pageRequest(page, size)).map(DistributorResponse::from).getContent();
    }

    @PostMapping("/distributors/{id}/suspend")
    public DistributorResponse suspendDistributor(@PathVariable UUID id) {
        Distributor distributor = distributorRepository.findById(id)
                .orElseThrow(() -> DomainException.notFound("Distributor not found"));
        distributor.setStatus(DistributorStatus.SUSPENDED);
        User owner = distributor.getUser();
        owner.setStatus(UserStatus.SUSPENDED);
        authService.invalidateSessions(owner);
        return DistributorResponse.from(distributorRepository.save(distributor));
    }

    @GetMapping("/needs")
    public List<AdminNeedResponse> needs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size
    ) {
        return needRepository.findAll(pageRequest(page, size)).map(AdminNeedResponse::from).getContent();
    }

    @GetMapping("/matches")
    public List<AdminMatchResponse> matches(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size
    ) {
        return matchRepository.findAll(pageRequest(page, size)).map(AdminMatchResponse::from).getContent();
    }

    @GetMapping("/unlocks")
    public List<Map<String, Object>> unlocks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size
    ) {
        return leadUnlockRepository.findAll(pageRequest(page, size)).map(this::unlockSummary).getContent();
    }

    @GetMapping("/credits/transactions")
    public List<CreditTransactionResponse> transactions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size
    ) {
        return creditTransactionRepository.findAll(pageRequest(page, size)).map(CreditTransactionResponse::from).getContent();
    }

    @PostMapping("/credits/grant")
    public WalletResponse grant(@Valid @RequestBody GrantCreditsRequest request, HttpServletRequest httpRequest) {
        String ip = httpRequest.getRemoteAddr();
        return creditService.grant(
                currentUser.requireUserId(),
                request.distributorId(),
                request.amount(),
                request.reason(),
                ip
        );
    }

    @GetMapping("/catalog/categories")
    public List<CatalogItemResponse> categories() {
        return categoryRepository.findAll().stream().map(CatalogItemResponse::from).toList();
    }

    @PostMapping("/catalog/categories")
    public CatalogItemResponse createCategory(@Valid @RequestBody CatalogWriteRequest request) {
        Category category = new Category();
        category.setCode(request.code().trim().toUpperCase());
        category.setName(request.name().trim());
        category.setActive(request.active() == null || request.active());
        return CatalogItemResponse.from(categoryRepository.save(category));
    }

    @PutMapping("/catalog/categories/{id}")
    public CatalogItemResponse updateCategory(@PathVariable UUID id, @Valid @RequestBody CatalogWriteRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> DomainException.notFound("Category not found"));
        category.setCode(request.code().trim().toUpperCase());
        category.setName(request.name().trim());
        if (request.active() != null) {
            category.setActive(request.active());
        }
        return CatalogItemResponse.from(categoryRepository.save(category));
    }

    @GetMapping("/catalog/establishment-types")
    public List<CatalogItemResponse> establishmentTypes() {
        return establishmentTypeRepository.findAll().stream().map(CatalogItemResponse::from).toList();
    }

    @PostMapping("/catalog/establishment-types")
    public CatalogItemResponse createType(@Valid @RequestBody CatalogWriteRequest request) {
        EstablishmentType type = new EstablishmentType();
        type.setCode(request.code().trim().toUpperCase());
        type.setName(request.name().trim());
        type.setActive(request.active() == null || request.active());
        return CatalogItemResponse.from(establishmentTypeRepository.save(type));
    }

    @PutMapping("/catalog/establishment-types/{id}")
    public CatalogItemResponse updateType(@PathVariable UUID id, @Valid @RequestBody CatalogWriteRequest request) {
        EstablishmentType type = establishmentTypeRepository.findById(id)
                .orElseThrow(() -> DomainException.notFound("Establishment type not found"));
        type.setCode(request.code().trim().toUpperCase());
        type.setName(request.name().trim());
        if (request.active() != null) {
            type.setActive(request.active());
        }
        return CatalogItemResponse.from(establishmentTypeRepository.save(type));
    }

    private AdminUserResponse setStatus(UUID id, UserStatus status) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> DomainException.notFound("User not found"));
        if (user.getId().equals(currentUser.requireUserId()) && status == UserStatus.SUSPENDED) {
            throw DomainException.badRequest("No puedes suspender tu propia cuenta de administrador");
        }
        user.setStatus(status);
        if (status == UserStatus.SUSPENDED) {
            authService.invalidateSessions(user);
            hostelryRepository.findByUserId(id).ifPresent(hostelry -> hostelry.setStatus(HostelryStatus.SUSPENDED));
            distributorRepository.findByUserId(id).ifPresent(distributor -> distributor.setStatus(DistributorStatus.SUSPENDED));
        } else if (status == UserStatus.ACTIVE && user.getDeletedAt() == null) {
            hostelryRepository.findByUserId(id).ifPresent(hostelry -> hostelry.setStatus(HostelryStatus.ACTIVE));
            distributorRepository.findByUserId(id).ifPresent(distributor -> distributor.setStatus(DistributorStatus.ACTIVE));
        }
        return toUserResponse(userRepository.save(user));
    }

    private AdminUserResponse toUserResponse(User user) {
        return AdminUserResponse.from(
                user,
                hostelryRepository.findByUserId(user.getId()).orElse(null),
                distributorRepository.findByUserId(user.getId()).orElse(null)
        );
    }

    private Map<String, Object> unlockSummary(LeadUnlock unlock) {
        return Map.of(
                "id", unlock.getId(),
                "matchId", unlock.getMatch().getId(),
                "distributorId", unlock.getDistributor().getId(),
                "creditsSpent", unlock.getCreditsSpent(),
                "createdAt", unlock.getCreatedAt()
        );
    }

    private PageRequest pageRequest(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100), Sort.by("createdAt").descending());
    }
}
