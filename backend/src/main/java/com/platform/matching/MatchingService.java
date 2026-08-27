package com.platform.matching;

import com.platform.analytics.AnalyticsEventType;
import com.platform.analytics.AnalyticsService;
import com.platform.coverage.CoverageArea;
import com.platform.coverage.CoverageAreaRepository;
import com.platform.distributors.Distributor;
import com.platform.distributors.DistributorRepository;
import com.platform.hostelries.Hostelry;
import com.platform.needs.Need;
import com.platform.needs.NeedRepository;
import com.platform.needs.NeedStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MatchingService {

    private final MatchRepository matchRepository;
    private final NeedRepository needRepository;
    private final DistributorRepository distributorRepository;
    private final CoverageAreaRepository coverageAreaRepository;
    private final AnalyticsService analyticsService;

    public MatchingService(
            MatchRepository matchRepository,
            NeedRepository needRepository,
            DistributorRepository distributorRepository,
            CoverageAreaRepository coverageAreaRepository,
            AnalyticsService analyticsService
    ) {
        this.matchRepository = matchRepository;
        this.needRepository = needRepository;
        this.distributorRepository = distributorRepository;
        this.coverageAreaRepository = coverageAreaRepository;
        this.analyticsService = analyticsService;
    }

    @Transactional
    public void recomputeForNeed(UUID needId) {
        Need need = needRepository.findById(needId).orElse(null);
        if (need == null || need.getStatus() != NeedStatus.ACTIVE) {
            detachNeed(needId);
            return;
        }
        List<MatchCandidate> candidates = toCandidates(matchRepository.findCandidateRowsForNeed(needId));
        Set<UUID> candidateDistributorIds = candidates.stream()
                .map(MatchCandidate::distributorId)
                .collect(Collectors.toSet());
        Hostelry hostelry = need.getHostelry();
        for (MatchCandidate candidate : candidates) {
            Distributor distributor = distributorRepository.findById(candidate.distributorId()).orElse(null);
            if (distributor == null) {
                continue;
            }
            Match match = matchRepository.findByHostelryIdAndDistributorId(hostelry.getId(), distributor.getId())
                    .orElseGet(() -> createMatch(hostelry, distributor, candidate.coverageAreaId()));
            upsertNeed(match, need, candidate.coverageAreaId());
            if (match.getStatus() == MatchStatus.OPEN) {
                coverageAreaRepository.findById(candidate.coverageAreaId()).ifPresent(match::setCoverageArea);
            }
        }
        for (Match match : List.copyOf(matchRepository.findByMatchedNeedsNeedId(needId))) {
            if (!candidateDistributorIds.contains(match.getDistributor().getId())) {
                removeNeed(match, needId);
            }
        }
    }

    @Transactional
    public void recomputeForDistributor(UUID distributorId) {
        Distributor distributor = distributorRepository.findById(distributorId).orElse(null);
        if (distributor == null) {
            return;
        }
        List<MatchCandidate> candidates = toCandidates(matchRepository.findCandidateRowsForDistributor(distributorId));
        Map<UUID, Need> needsById = new HashMap<>();
        Map<UUID, List<MatchCandidate>> byHostelry = new HashMap<>();
        for (MatchCandidate candidate : candidates) {
            Need need = needRepository.findById(candidate.needId()).orElse(null);
            if (need == null) {
                continue;
            }
            needsById.put(need.getId(), need);
            byHostelry.computeIfAbsent(need.getHostelry().getId(), ignored -> new ArrayList<>()).add(candidate);
        }
        List<Match> existing = matchRepository.findByDistributorId(distributorId);
        Map<UUID, Match> byHostelryId = existing.stream()
                .collect(Collectors.toMap(match -> match.getHostelry().getId(), Function.identity()));
        Set<UUID> candidateHostelries = byHostelry.keySet();
        for (Map.Entry<UUID, List<MatchCandidate>> entry : byHostelry.entrySet()) {
            List<MatchCandidate> hostelryCandidates = entry.getValue();
            MatchCandidate first = hostelryCandidates.getFirst();
            Need firstNeed = needsById.get(first.needId());
            Match match = byHostelryId.get(entry.getKey());
            if (match == null) {
                match = createMatch(firstNeed.getHostelry(), distributor, first.coverageAreaId());
            }
            Set<UUID> candidateNeedIds = new HashSet<>();
            for (MatchCandidate candidate : hostelryCandidates) {
                Need need = needsById.get(candidate.needId());
                if (need == null) {
                    continue;
                }
                candidateNeedIds.add(need.getId());
                upsertNeed(match, need, candidate.coverageAreaId());
            }
            match.getMatchedNeeds().removeIf(item -> !candidateNeedIds.contains(item.getNeed().getId()));
            if (match.getStatus() == MatchStatus.OPEN) {
                coverageAreaRepository.findById(first.coverageAreaId()).ifPresent(match::setCoverageArea);
            }
        }
        for (Match match : existing) {
            if (candidateHostelries.contains(match.getHostelry().getId())) {
                continue;
            }
            if (match.getStatus() == MatchStatus.OPEN) {
                matchRepository.delete(match);
            } else {
                match.getMatchedNeeds().clear();
            }
        }
    }

    private void detachNeed(UUID needId) {
        for (Match match : List.copyOf(matchRepository.findByMatchedNeedsNeedId(needId))) {
            removeNeed(match, needId);
        }
    }

    private void removeNeed(Match match, UUID needId) {
        match.getMatchedNeeds().removeIf(item -> item.getNeed().getId().equals(needId));
        if (match.getMatchedNeeds().isEmpty() && match.getStatus() == MatchStatus.OPEN) {
            matchRepository.delete(match);
        }
    }

    private void upsertNeed(Match match, Need need, UUID coverageAreaId) {
        for (MatchNeed existing : match.getMatchedNeeds()) {
            if (existing.getNeed().getId().equals(need.getId())) {
                coverageAreaRepository.findById(coverageAreaId).ifPresent(existing::setCoverageArea);
                return;
            }
        }
        MatchNeed item = new MatchNeed();
        item.setMatch(match);
        item.setNeed(need);
        coverageAreaRepository.findById(coverageAreaId).ifPresent(item::setCoverageArea);
        match.getMatchedNeeds().add(item);
    }

    private Match createMatch(Hostelry hostelry, Distributor distributor, UUID coverageAreaId) {
        Match match = new Match();
        match.setHostelry(hostelry);
        match.setDistributor(distributor);
        coverageAreaRepository.findById(coverageAreaId).ifPresent(match::setCoverageArea);
        match.setStatus(MatchStatus.OPEN);
        matchRepository.save(match);
        analyticsService.record(AnalyticsEventType.MATCH_CREATED, distributor.getUser().getId(), match.getId());
        return match;
    }

    private List<MatchCandidate> toCandidates(List<Object[]> rows) {
        return rows.stream()
                .map(row -> new MatchCandidate(asUuid(row[0]), asUuid(row[1]), asUuid(row[2])))
                .toList();
    }

    private UUID asUuid(Object value) {
        if (value instanceof UUID uuid) {
            return uuid;
        }
        return UUID.fromString(value.toString());
    }
}
