package com.platform.leads;

import com.platform.analytics.AnalyticsEventType;
import com.platform.analytics.AnalyticsService;
import com.platform.common.api.DomainException;
import com.platform.common.config.AppProperties;
import com.platform.coverage.CoverageArea;
import com.platform.coverage.CoverageAreaRepository;
import com.platform.distributors.Distributor;
import com.platform.distributors.DistributorService;
import com.platform.distributors.ProductRepository;
import com.platform.hostelries.Hostelry;
import com.platform.hostelries.HostelryRepository;
import com.platform.hostelries.HostelryService;
import com.platform.leads.dto.DistributorPublicResponse;
import com.platform.leads.dto.HostelryMatchResponse;
import com.platform.leads.dto.MailDeliveryResponse;
import com.platform.leads.dto.PublicOpportunityResponse;
import com.platform.matching.DealOutcome;
import com.platform.matching.Match;
import com.platform.matching.MatchRepository;
import com.platform.matching.MatchStatus;
import com.platform.needs.Need;
import com.platform.needs.NeedStatus;
import com.platform.notify.MarketplaceMailService;
import com.platform.ratings.RatingService;
import com.platform.ratings.RatingSubjectType;
import com.platform.ratings.dto.RatingSummaryResponse;
import com.platform.reports.HostelryReport;
import com.platform.reports.HostelryReportRepository;
import com.platform.reports.dto.OpportunityReportView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class OpportunityService {

    private static final Set<MatchStatus> CONNECTED_STATUSES =
            Set.of(MatchStatus.INTERESTED, MatchStatus.UNLOCKED, MatchStatus.CONTACTED);

    private final MatchRepository matchRepository;
    private final InterestRepository interestRepository;
    private final DistributorService distributorService;
    private final HostelryService hostelryService;
    private final HostelryRepository hostelryRepository;
    private final CoverageAreaRepository coverageAreaRepository;
    private final ProductRepository productRepository;
    private final AnalyticsService analyticsService;
    private final IntroductionMailService introductionMailService;
    private final RatingService ratingService;
    private final HostelryReportRepository reportRepository;
    private final AppProperties appProperties;
    private final MarketplaceMailService marketplaceMailService;

    public OpportunityService(
            MatchRepository matchRepository,
            InterestRepository interestRepository,
            DistributorService distributorService,
            HostelryService hostelryService,
            HostelryRepository hostelryRepository,
            CoverageAreaRepository coverageAreaRepository,
            ProductRepository productRepository,
            AnalyticsService analyticsService,
            IntroductionMailService introductionMailService,
            RatingService ratingService,
            HostelryReportRepository reportRepository,
            AppProperties appProperties,
            MarketplaceMailService marketplaceMailService
    ) {
        this.matchRepository = matchRepository;
        this.interestRepository = interestRepository;
        this.distributorService = distributorService;
        this.hostelryService = hostelryService;
        this.hostelryRepository = hostelryRepository;
        this.coverageAreaRepository = coverageAreaRepository;
        this.productRepository = productRepository;
        this.analyticsService = analyticsService;
        this.introductionMailService = introductionMailService;
        this.ratingService = ratingService;
        this.reportRepository = reportRepository;
        this.appProperties = appProperties;
        this.marketplaceMailService = marketplaceMailService;
    }

    @Transactional(readOnly = true)
    public List<PublicOpportunityResponse> listOpportunities(UUID userId) {
        Distributor distributor = distributorService.requireMine(userId);
        List<Match> matches = matchRepository.findByDistributorOrderByCreatedAtDesc(distributor).stream()
                .filter(this::visibleToDistributor)
                .toList();
        return toOpportunities(matches, userId);
    }

    @Transactional(readOnly = true)
    public PublicOpportunityResponse getOpportunity(UUID userId, UUID matchId) {
        Match match = requireDistributorMatch(userId, matchId);
        if (!visibleToDistributor(match)) {
            throw DomainException.notFound("Opportunity not found");
        }
        return toOpportunity(match, userId);
    }

    public PublicOpportunityResponse viewDistributorOpportunity(Match match, UUID userId) {
        return toOpportunity(match, userId);
    }

    @Transactional
    public HostelryMatchResponse expressHosteleroInterest(UUID userId, UUID matchId) {
        Hostelry hostelry = hostelryService.requireMine(userId);
        Match match = matchRepository.findByIdAndHostelryId(matchId, hostelry.getId())
                .orElseThrow(() -> DomainException.notFound("Match not found"));
        if (!match.hasActiveNeed() || match.getStatus() == MatchStatus.CLOSED) {
            throw DomainException.badRequest("Esta conexión ya no está activa");
        }
        if (match.getStatus() == MatchStatus.OPEN) {
            requireConnectionSlot(hostelry, userId);
            requireNeedSlot(hostelry, match, userId);
        }
        if (interestRepository.findByMatch(match).isEmpty()) {
            Interest interest = new Interest();
            interest.setMatch(match);
            interest.setDistributor(match.getDistributor());
            interest.setHostelry(hostelry);
            interestRepository.save(interest);
            analyticsService.record(AnalyticsEventType.INTEREST_CREATED, userId, match.getId());
        }
        if (match.getStatus() == MatchStatus.OPEN) {
            match.setStatus(MatchStatus.INTERESTED);
        }
        Match persisted = matchRepository.save(match);
        marketplaceMailService.notifyDistributorOfInterest(persisted);
        return toHostelryMatch(persisted, userId);
    }

    @Transactional(readOnly = true)
    public List<HostelryMatchResponse> listHostelryMatches(UUID userId) {
        Hostelry hostelry = hostelryService.requireMine(userId);
        List<Match> matches = matchRepository.findByHostelryIdOrderByCreatedAtDesc(hostelry.getId()).stream()
                .filter(this::visibleToHostelero)
                .toList();
        Map<UUID, RatingSummaryResponse> ratings = ratingService.summaries(
                RatingSubjectType.DISTRIBUTOR,
                matches.stream().map(match -> match.getDistributor().getId()).collect(Collectors.toSet())
        );
        Map<UUID, Integer> myScores = ratingService.scoresByMatch(
                matches.stream().map(Match::getId).toList(),
                userId
        );
        return matches.stream()
                .map(match -> toHostelryMatch(match, ratings, myScores.get(match.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public HostelryMatchResponse getHostelryMatch(UUID userId, UUID matchId) {
        Hostelry hostelry = hostelryService.requireMine(userId);
        Match match = matchRepository.findByIdAndHostelryId(matchId, hostelry.getId())
                .orElseThrow(() -> DomainException.notFound("Match not found"));
        return toHostelryMatch(match, userId);
    }

    public Match requireDistributorMatch(UUID userId, UUID matchId) {
        Distributor distributor = distributorService.requireMine(userId);
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> DomainException.notFound("Opportunity not found"));
        if (!match.getDistributor().getId().equals(distributor.getId())) {
            throw DomainException.forbidden("Esta solicitud no es tuya");
        }
        return match;
    }

    @Transactional
    public PublicOpportunityResponse sendIntroduction(UUID userId, UUID matchId) {
        Match match = requireDistributorMatch(userId, matchId);
        if (!isAccepted(match)) {
            throw DomainException.badRequest("Acepta la conexión antes de enviar tu ficha");
        }
        Distributor distributor = match.getDistributor();
        var catalog = introductionMailService.resolveCatalog(distributor, CatalogSource.PROFILE, null);
        introductionMailService.send(
                distributor,
                match.getHostelry(),
                introductionMailService.resolvedSubject(distributor, null),
                introductionMailService.resolvedBodyTemplate(distributor, null),
                catalog
        );
        match.setStatus(MatchStatus.CONTACTED);
        analyticsService.record(AnalyticsEventType.INTRODUCTION_SENT, userId, match.getId());
        return toOpportunity(match, userId);
    }

    @Transactional
    public PublicOpportunityResponse recordOutcome(UUID userId, UUID matchId, DealOutcome outcome) {
        Match match = requireDistributorMatch(userId, matchId);
        if (!isAccepted(match)) {
            throw DomainException.badRequest("Solo puedes marcar el resultado tras aceptar la conexión");
        }
        if (match.getOutcome() != outcome) {
            match.recordOutcome(outcome);
            matchRepository.save(match);
            if (outcome != null) {
                analyticsService.record(
                        outcome == DealOutcome.WON ? AnalyticsEventType.DEAL_WON : AnalyticsEventType.DEAL_LOST,
                        userId,
                        match.getId()
                );
            }
        }
        return toOpportunity(match, userId);
    }

    @Transactional
    public PublicOpportunityResponse rateAsDistributor(UUID userId, UUID matchId, int score) {
        Match match = requireDistributorMatch(userId, matchId);
        if (!visibleToDistributor(match)) {
            throw DomainException.notFound("Opportunity not found");
        }
        ratingService.rate(userId, match.getId(), score);
        return toOpportunity(match, userId);
    }

    @Transactional
    public HostelryMatchResponse rateAsHostelero(UUID userId, UUID matchId, int score) {
        Hostelry hostelry = hostelryService.requireMine(userId);
        Match match = matchRepository.findByIdAndHostelryId(matchId, hostelry.getId())
                .orElseThrow(() -> DomainException.notFound("Match not found"));
        ratingService.rate(userId, match.getId(), score);
        return toHostelryMatch(match, userId);
    }

    /**
     * A hostelero can only be connected with a few distributors at once, so a paid lead never
     * becomes a mass auction. Accepted connections on closed needs free their slot.
     */
    private void requireConnectionSlot(Hostelry hostelry, UUID userId) {
        int max = appProperties.getLeads().getMaxConnectionsPerHostelry();
        if (max <= 0) {
            return;
        }
        long used = connectionCounts(List.of(hostelry.getId())).getOrDefault(hostelry.getId(), 0L);
        if (used >= max) {
            analyticsService.record(AnalyticsEventType.INTEREST_LIMIT_REACHED, userId, hostelry.getId());
            throw DomainException.unprocessable(
                    "INTEREST_LIMIT_REACHED",
                    "You are already talking to " + max + " distributors. Close a need to request more."
            );
        }
    }

    /**
     * Each need can be shared with only a few distributors. The interest is allowed while at least
     * one of the needs this distributor covers still has room.
     */
    private void requireNeedSlot(Hostelry hostelry, Match match, UUID userId) {
        int max = appProperties.getLeads().getMaxConnectionsPerNeed();
        if (max <= 0) {
            return;
        }
        Map<UUID, Long> perNeed = matchRepository.findByHostelryIdOrderByCreatedAtDesc(hostelry.getId()).stream()
                .filter(other -> !other.getId().equals(match.getId()))
                .filter(other -> CONNECTED_STATUSES.contains(other.getStatus()))
                .flatMap(other -> other.activeNeeds().stream())
                .collect(Collectors.groupingBy(Need::getId, Collectors.counting()));
        boolean room = match.activeNeeds().stream()
                .anyMatch(need -> perNeed.getOrDefault(need.getId(), 0L) < max);
        if (!room) {
            analyticsService.record(AnalyticsEventType.INTEREST_LIMIT_REACHED, userId, hostelry.getId());
            throw DomainException.unprocessable(
                    "NEED_INTEREST_LIMIT_REACHED",
                    "Ya has pedido contacto a " + max + " proveedores para esta necesidad. Espera su respuesta o cierra la necesidad."
            );
        }
    }

    private Map<UUID, Long> connectionCounts(Collection<UUID> hostelryIds) {
        if (hostelryIds.isEmpty()) {
            return Map.of();
        }
        return matchRepository.countConnectionsByHostelry(hostelryIds, CONNECTED_STATUSES, NeedStatus.ACTIVE)
                .stream()
                .collect(Collectors.toMap(row -> (UUID) row[0], row -> (Long) row[1]));
    }

    private boolean isAccepted(Match match) {
        return match.getStatus() == MatchStatus.UNLOCKED || match.getStatus() == MatchStatus.CONTACTED;
    }

    private boolean visibleToHostelero(Match match) {
        if (match.getStatus() == MatchStatus.CLOSED) {
            return false;
        }
        return isAccepted(match) || match.hasActiveNeed();
    }

    public boolean canViewCatalog(UUID userId, Distributor distributor) {
        if (distributor.getUser().getId().equals(userId)) {
            return true;
        }
        return hostelryRepository.findByUserId(userId)
                .map(hostelry -> {
                    // The catalogue carries the brand: only after the connection is accepted.
                    return matchRepository.existsByDistributorIdAndHostelryIdAndStatusIn(
                            distributor.getId(),
                            hostelry.getId(),
                            Set.of(MatchStatus.UNLOCKED, MatchStatus.CONTACTED)
                    );
                })
                .orElse(false);
    }

    private List<PublicOpportunityResponse> toOpportunities(List<Match> matches, UUID userId) {
        Map<UUID, RatingSummaryResponse> ratings = ratingService.summaries(
                RatingSubjectType.HOSTELRY,
                matches.stream().map(match -> match.getHostelry().getId()).collect(Collectors.toSet())
        );
        List<UUID> matchIds = matches.stream().map(Match::getId).toList();
        Map<UUID, Integer> myScores = ratingService.scoresByMatch(matchIds, userId);
        Map<UUID, HostelryReport> reports = matchIds.isEmpty()
                ? Map.of()
                : reportRepository.findByMatchIdIn(matchIds).stream()
                        .collect(Collectors.toMap(report -> report.getMatch().getId(), report -> report));
        Map<UUID, Long> connections = connectionCounts(
                matches.stream().map(match -> match.getHostelry().getId()).collect(Collectors.toSet())
        );
        return matches.stream()
                .map(match -> PublicOpportunityResponse.from(
                        match,
                        isAccepted(match),
                        ratings.getOrDefault(match.getHostelry().getId(), RatingSummaryResponse.empty()),
                        myScores.get(match.getId()),
                        mailDelivery(match),
                        reports.containsKey(match.getId())
                                ? OpportunityReportView.from(reports.get(match.getId()))
                                : null,
                        hostelryService.showcase(match.getHostelry()),
                        otherProviders(match, connections)
                ))
                .toList();
    }

    private static int otherProviders(Match match, Map<UUID, Long> connections) {
        long total = connections.getOrDefault(match.getHostelry().getId(), 0L);
        boolean self = CONNECTED_STATUSES.contains(match.getStatus()) && match.hasActiveNeed();
        return (int) Math.max(0, self ? total - 1 : total);
    }

    private PublicOpportunityResponse toOpportunity(Match match, UUID userId) {
        return toOpportunities(List.of(match), userId).getFirst();
    }

    private HostelryMatchResponse toHostelryMatch(Match match, UUID userId) {
        RatingSummaryResponse rating = ratingService.summary(
                RatingSubjectType.DISTRIBUTOR,
                match.getDistributor().getId()
        );
        Integer myScore = ratingService.scoresByMatch(List.of(match.getId()), userId).get(match.getId());
        return toHostelryMatch(match, Map.of(match.getDistributor().getId(), rating), myScore);
    }

    private HostelryMatchResponse toHostelryMatch(
            Match match,
            Map<UUID, RatingSummaryResponse> ratings,
            Integer myScore
    ) {
        Distributor distributor = match.getDistributor();
        boolean revealContact = isAccepted(match);
        List<String> zones = coverageAreaRepository.findByDistributorIdAndActiveTrue(distributor.getId()).stream()
                .map(OpportunityService::zoneLabel)
                .toList();
        return HostelryMatchResponse.from(
                match,
                DistributorPublicResponse.shopWindow(
                        distributor,
                        zones,
                        productRepository.findByDistributorIdOrderByNameAsc(distributor.getId()),
                        revealContact,
                        ratings.getOrDefault(distributor.getId(), RatingSummaryResponse.empty())
                ),
                myScore
        );
    }

    private MailDeliveryResponse mailDelivery(Match match) {
        if (match.getStatus() != MatchStatus.CONTACTED) {
            return null;
        }
        return new MailDeliveryResponse(
                match.getHostelry().getEmail(),
                appProperties.getMail().isLocalCapture(),
                appProperties.getMail().getInboxUrl()
        );
    }

    private static String zoneLabel(CoverageArea area) {
        String categories = area.getCategories().stream()
                .map(category -> category.getName())
                .sorted()
                .collect(Collectors.joining(", "));
        if (categories.isBlank()) {
            return area.getName();
        }
        return area.getName() + " (" + categories + ")";
    }

    private boolean visibleToDistributor(Match match) {
        if (match.getStatus() == MatchStatus.CLOSED) {
            return false;
        }
        return isAccepted(match) || match.hasActiveNeed();
    }
}
