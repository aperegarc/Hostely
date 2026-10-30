package com.platform.promotions;

import com.platform.leads.dto.DistributorPublicResponse;
import com.platform.analytics.AnalyticsEventType;
import com.platform.analytics.AnalyticsService;
import com.platform.catalog.Category;
import com.platform.catalog.CategoryRepository;
import com.platform.common.api.DomainException;
import com.platform.common.config.AppProperties;
import com.platform.common.storage.ImageStorageService;
import com.platform.credits.CreditService;
import com.platform.distributors.Distributor;
import com.platform.distributors.DistributorService;
import com.platform.hostelries.Hostelry;
import com.platform.hostelries.HostelryService;
import com.platform.hostelries.HostelryService;
import com.platform.matching.Match;
import com.platform.matching.MatchRepository;
import com.platform.matching.MatchStatus;
import com.platform.promotions.dto.HostelryPromotionResponse;
import com.platform.promotions.dto.PromotionResponse;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class PromotionService {

    private final PromotionRepository promotionRepository;
    private final DistributorService distributorService;
    private final HostelryService hostelryService;
    private final CategoryRepository categoryRepository;
    private final CreditService creditService;
    private final ImageStorageService imageStorageService;
    private final MatchRepository matchRepository;
    private final AppProperties appProperties;
    private final AnalyticsService analyticsService;

    public PromotionService(
            PromotionRepository promotionRepository,
            DistributorService distributorService,
            HostelryService hostelryService,
            CategoryRepository categoryRepository,
            CreditService creditService,
            ImageStorageService imageStorageService,
            MatchRepository matchRepository,
            AppProperties appProperties,
            AnalyticsService analyticsService
    ) {
        this.promotionRepository = promotionRepository;
        this.distributorService = distributorService;
        this.hostelryService = hostelryService;
        this.categoryRepository = categoryRepository;
        this.creditService = creditService;
        this.imageStorageService = imageStorageService;
        this.matchRepository = matchRepository;
        this.appProperties = appProperties;
        this.analyticsService = analyticsService;
    }

    @Transactional(readOnly = true)
    public List<PromotionResponse> listMine(UUID userId) {
        Distributor distributor = distributorService.requireMine(userId);
        Instant now = Instant.now();
        return promotionRepository.findByDistributorIdOrderByCreatedAtDesc(distributor.getId()).stream()
                .map(promotion -> PromotionResponse.from(promotion, now))
                .toList();
    }

    @Transactional
    public PromotionResponse publish(
            UUID userId,
            String headline,
            String body,
            UUID categoryId,
            MultipartFile image
    ) {
        Distributor distributor = distributorService.requireMine(userId);
        if (promotionRepository.existsByDistributorIdAndStatusAndEndsAtAfter(
                distributor.getId(), PromotionStatus.ACTIVE, Instant.now())) {
            throw DomainException.conflict("Ya tienes una vitrina activa. Páusala o espera a que termine.");
        }
        Category category = null;
        if (categoryId != null) {
            category = categoryRepository.findById(categoryId)
                    .filter(Category::isActive)
                    .orElseThrow(() -> DomainException.badRequest("Esa categoría no existe"));
            boolean sells = distributor.getCategories().stream().anyMatch(item -> item.getId().equals(categoryId));
            if (!sells) {
                throw DomainException.unprocessable("CATEGORY_NOT_IN_CATALOG", "Pick a category from your shop window");
            }
        }
        String trimmedHeadline = headline == null ? "" : headline.trim();
        if (trimmedHeadline.isBlank() || trimmedHeadline.length() > 80) {
            throw DomainException.badRequest("El titular es obligatorio (máx. 80 caracteres)");
        }
        String trimmedBody = body == null || body.isBlank() ? null : body.trim();
        if (trimmedBody != null && trimmedBody.length() > 280) {
            throw DomainException.badRequest("El texto es demasiado largo");
        }

        int cost = creditService.chargePromotion(distributor, "Vitrina: " + trimmedHeadline);
        Instant now = Instant.now();
        Promotion promotion = new Promotion();
        promotion.setDistributor(distributor);
        promotion.setCategory(category);
        promotion.setHeadline(trimmedHeadline);
        promotion.setBody(trimmedBody);
        if (image != null && !image.isEmpty()) {
            promotion.setImageStorageKey(imageStorageService.store(image).key());
        }
        promotion.setStatus(PromotionStatus.ACTIVE);
        promotion.setStartsAt(now);
        promotion.setEndsAt(now.plus(appProperties.getAds().getDurationDays(), ChronoUnit.DAYS));
        promotion.setCreditsSpent(cost);
        promotionRepository.save(promotion);
        analyticsService.record(AnalyticsEventType.PROMOTION_PUBLISHED, userId, promotion.getId());
        return PromotionResponse.from(promotion, now);
    }

    @Transactional
    public PromotionResponse pause(UUID userId, UUID promotionId) {
        Distributor distributor = distributorService.requireMine(userId);
        Promotion promotion = promotionRepository.findByIdAndDistributorId(promotionId, distributor.getId())
                .orElseThrow(() -> DomainException.notFound("Promotion not found"));
        promotion.setStatus(PromotionStatus.PAUSED);
        return PromotionResponse.from(promotion, Instant.now());
    }

    @Transactional(readOnly = true)
    public List<HostelryPromotionResponse> listForHostelero(UUID userId) {
        Hostelry hostelry = hostelryService.requireMine(userId);
        Instant now = Instant.now();
        return promotionRepository.findLiveIdsForHostelry(hostelry.getId(), now).stream()
                .map(id -> promotionRepository.findById(id).orElse(null))
                .filter(promotion -> promotion != null)
                .map(promotion -> toHostelryView(promotion, hostelry))
                .toList();
    }

    @Transactional(readOnly = true)
    public ImageResource imageForDistributor(UUID userId, UUID promotionId) {
        Distributor distributor = distributorService.requireMine(userId);
        Promotion promotion = promotionRepository.findByIdAndDistributorId(promotionId, distributor.getId())
                .orElseThrow(() -> DomainException.notFound("Promotion not found"));
        return image(promotion);
    }

    @Transactional(readOnly = true)
    public ImageResource imageForHostelero(UUID userId, UUID promotionId) {
        Hostelry hostelry = hostelryService.requireMine(userId);
        Instant now = Instant.now();
        boolean visible = promotionRepository.findLiveIdsForHostelry(hostelry.getId(), now).contains(promotionId);
        if (!visible) {
            throw DomainException.forbidden("Esta oferta no está disponible en tu zona");
        }
        Promotion promotion = promotionRepository.findById(promotionId)
                .orElseThrow(() -> DomainException.notFound("Promotion not found"));
        return image(promotion);
    }

    private HostelryPromotionResponse toHostelryView(Promotion promotion, Hostelry hostelry) {
        Distributor distributor = promotion.getDistributor();
        Match match = matchRepository.findByHostelryIdAndDistributorId(hostelry.getId(), distributor.getId())
                .orElse(null);
        boolean canRequest = match != null
                && match.getStatus() == MatchStatus.OPEN
                && match.hasActiveNeed();
        // Like the shop window: the brand only shows once the connection is accepted.
        boolean connected = match != null
                && (match.getStatus() == MatchStatus.UNLOCKED || match.getStatus() == MatchStatus.CONTACTED);
        String name = distributor.getCompanyName();
        return new HostelryPromotionResponse(
                promotion.getId(),
                connected ? promotion.getHeadline() : DistributorPublicResponse.hideName(promotion.getHeadline(), name),
                connected ? promotion.getBody() : DistributorPublicResponse.hideName(promotion.getBody(), name),
                promotion.hasImage(),
                promotion.getCategory() == null ? null : com.platform.catalog.dto.CatalogItemResponse.from(promotion.getCategory()),
                connected ? name : DistributorPublicResponse.alias(distributor),
                distributor.getId(),
                match == null ? null : match.getId(),
                canRequest,
                promotion.getEndsAt()
        );
    }

    private ImageResource image(Promotion promotion) {
        if (!promotion.hasImage()) {
            throw DomainException.notFound("No image uploaded");
        }
        return new ImageResource(
                imageStorageService.load(promotion.getImageStorageKey()),
                imageStorageService.mediaType(promotion.getImageStorageKey())
        );
    }

    public record ImageResource(Resource resource, MediaType mediaType) {
    }
}
