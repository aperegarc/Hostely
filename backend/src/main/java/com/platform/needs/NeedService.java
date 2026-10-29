package com.platform.needs;

import com.platform.analytics.AnalyticsEventType;
import com.platform.analytics.AnalyticsService;
import com.platform.catalog.Category;
import com.platform.catalog.CategoryRepository;
import com.platform.common.api.DomainException;
import com.platform.hostelries.Hostelry;
import com.platform.hostelries.HostelryService;
import com.platform.matching.MatchingService;
import com.platform.needs.dto.NeedResponse;
import com.platform.needs.dto.UpsertNeedRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class NeedService {

    private final NeedRepository needRepository;
    private final CategoryRepository categoryRepository;
    private final HostelryService hostelryService;
    private final MatchingService matchingService;
    private final AnalyticsService analyticsService;

    public NeedService(
            NeedRepository needRepository,
            CategoryRepository categoryRepository,
            HostelryService hostelryService,
            MatchingService matchingService,
            AnalyticsService analyticsService
    ) {
        this.needRepository = needRepository;
        this.categoryRepository = categoryRepository;
        this.hostelryService = hostelryService;
        this.matchingService = matchingService;
        this.analyticsService = analyticsService;
    }

    @Transactional(readOnly = true)
    public List<NeedResponse> listMine(UUID userId) {
        Hostelry hostelry = hostelryService.requireMine(userId);
        return needRepository.findByHostelryIdOrderByCreatedAtDesc(hostelry.getId()).stream()
                .map(NeedResponse::from)
                .toList();
    }

    @Transactional
    public NeedResponse create(UUID userId, UpsertNeedRequest request) {
        Hostelry hostelry = hostelryService.requireMine(userId);
        Need need = new Need();
        need.setHostelry(hostelry);
        apply(need, request);
        need.setStatus(NeedStatus.DRAFT);
        needRepository.save(need);
        analyticsService.record(AnalyticsEventType.NEED_CREATED, userId, need.getId());
        return NeedResponse.from(need);
    }

    @Transactional
    public NeedResponse update(UUID userId, UUID needId, UpsertNeedRequest request) {
        Need need = requireOwned(userId, needId);
        if (need.getStatus() == NeedStatus.CLOSED || need.getStatus() == NeedStatus.EXPIRED) {
            throw DomainException.badRequest("Closed or expired needs cannot be edited");
        }
        apply(need, request);
        needRepository.save(need);
        if (need.getStatus() == NeedStatus.ACTIVE) {
            matchingService.recomputeForNeed(need.getId());
        }
        return NeedResponse.from(need);
    }

    @Transactional
    public NeedResponse activate(UUID userId, UUID needId) {
        Need need = requireOwned(userId, needId);
        if (need.getStatus() == NeedStatus.CLOSED || need.getStatus() == NeedStatus.EXPIRED) {
            throw DomainException.badRequest("Cannot activate a closed or expired need");
        }
        need.setStatus(NeedStatus.ACTIVE);
        needRepository.save(need);
        matchingService.recomputeForNeed(need.getId());
        return NeedResponse.from(need);
    }

    @Transactional
    public NeedResponse close(UUID userId, UUID needId) {
        Need need = requireOwned(userId, needId);
        need.setStatus(NeedStatus.CLOSED);
        needRepository.save(need);
        matchingService.recomputeForNeed(need.getId());
        return NeedResponse.from(need);
    }

    private void apply(Need need, UpsertNeedRequest request) {
        Category category = categoryRepository.findById(request.categoryId())
                .filter(Category::isActive)
                .orElseThrow(() -> DomainException.badRequest("Unknown category"));
        need.setCategory(category);
        need.setTitle(blankToNull(request.title()));
        need.setDescription(blankToNull(request.description()));
        need.setExpiresAt(request.expiresAt());
        need.setUrgency(request.urgency());
        need.setMonthlySpend(request.monthlySpend());
        need.setSwitchReason(request.switchReason());
    }

    private Need requireOwned(UUID userId, UUID needId) {
        Hostelry hostelry = hostelryService.requireMine(userId);
        Need need = needRepository.findById(needId)
                .orElseThrow(() -> DomainException.notFound("Need not found"));
        if (!need.getHostelry().getId().equals(hostelry.getId())) {
            throw DomainException.forbidden("Cannot modify another hostelry's need");
        }
        return need;
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
