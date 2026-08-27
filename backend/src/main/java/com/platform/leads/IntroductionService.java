package com.platform.leads;

import com.platform.analytics.AnalyticsEventType;
import com.platform.analytics.AnalyticsService;
import com.platform.common.api.DomainException;
import com.platform.common.config.AppProperties;
import com.platform.distributors.Distributor;
import com.platform.distributors.DistributorService;
import com.platform.leads.dto.ConnectedClientResponse;
import com.platform.leads.dto.IntroductionBatchResponse;
import com.platform.leads.dto.IntroductionSendResult;
import com.platform.leads.dto.IntroductionTemplateResponse;
import com.platform.leads.dto.MailDeliveryResponse;
import com.platform.leads.dto.PublicOpportunityResponse;
import com.platform.leads.dto.SaveIntroductionTemplateRequest;
import com.platform.matching.Match;
import com.platform.matching.MatchRepository;
import com.platform.matching.MatchStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class IntroductionService {

    static final int MAX_RECIPIENTS = 50;

    private final DistributorService distributorService;
    private final MatchRepository matchRepository;
    private final MailingGroupRepository mailingGroupRepository;
    private final IntroductionMailService introductionMailService;
    private final AnalyticsService analyticsService;
    private final AppProperties appProperties;
    private final OpportunityService opportunityService;
    private final TransactionTemplate transactionTemplate;

    public IntroductionService(
            DistributorService distributorService,
            MatchRepository matchRepository,
            MailingGroupRepository mailingGroupRepository,
            IntroductionMailService introductionMailService,
            AnalyticsService analyticsService,
            AppProperties appProperties,
            OpportunityService opportunityService,
            PlatformTransactionManager transactionManager
    ) {
        this.distributorService = distributorService;
        this.matchRepository = matchRepository;
        this.mailingGroupRepository = mailingGroupRepository;
        this.introductionMailService = introductionMailService;
        this.analyticsService = analyticsService;
        this.appProperties = appProperties;
        this.opportunityService = opportunityService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Transactional(readOnly = true)
    public IntroductionTemplateResponse template(UUID userId) {
        Distributor distributor = distributorService.requireMine(userId);
        boolean customSubject = distributor.getIntroSubject() != null && !distributor.getIntroSubject().isBlank();
        boolean customBody = distributor.getIntroBody() != null && !distributor.getIntroBody().isBlank();
        return new IntroductionTemplateResponse(
                customSubject ? distributor.getIntroSubject() : introductionMailService.defaultSubject(distributor),
                customBody ? distributor.getIntroBody() : introductionMailService.defaultBody(),
                !customSubject,
                !customBody,
                distributor.hasCatalogPdf(),
                distributor.getCatalogPdfOriginalName(),
                CatalogSource.PROFILE
        );
    }

    @Transactional
    public IntroductionTemplateResponse saveTemplate(UUID userId, SaveIntroductionTemplateRequest request) {
        Distributor distributor = distributorService.requireMine(userId);
        distributor.setIntroSubject(blankToNull(request.subject(), IntroductionMailService.MAX_SUBJECT));
        distributor.setIntroBody(blankToNull(request.body(), IntroductionMailService.MAX_BODY));
        return template(userId);
    }

    @Transactional(readOnly = true)
    public List<ConnectedClientResponse> recipients(UUID userId) {
        Distributor distributor = distributorService.requireMine(userId);
        return matchRepository.findByDistributorAndStatusInOrderByCreatedAtDesc(
                        distributor,
                        List.of(MatchStatus.UNLOCKED, MatchStatus.CONTACTED)
                ).stream()
                .map(ConnectedClientResponse::from)
                .toList();
    }

    public PublicOpportunityResponse sendOne(
            UUID userId,
            UUID matchId,
            String subject,
            String body,
            boolean saveAsDefault,
            CatalogSource catalogSource,
            MultipartFile file
    ) {
        IntroductionBatchResponse batch = send(
                userId, List.of(matchId), null, subject, body, saveAsDefault, catalogSource, file
        );
        if (batch.sent() == 0) {
            IntroductionSendResult first = batch.results().isEmpty() ? null : batch.results().getFirst();
            throw DomainException.unprocessable(
                    "MAIL_SEND_FAILED",
                    first == null || first.error() == null
                            ? "Could not send the introduction email."
                            : first.error()
            );
        }
        return opportunityService.getOpportunity(userId, matchId);
    }

    public IntroductionBatchResponse send(
            UUID userId,
            List<UUID> matchIds,
            UUID groupId,
            String subject,
            String body,
            boolean saveAsDefault,
            CatalogSource catalogSource,
            MultipartFile file
    ) {
        PreparedSend prepared = transactionTemplate.execute(status -> {
            Distributor distributor = distributorService.requireMine(userId);
            List<Match> matches = resolveRecipients(distributor, matchIds, groupId);
            if (saveAsDefault) {
                persistTemplate(distributor, subject, body);
            }
            return new PreparedSend(
                    distributor,
                    matches,
                    introductionMailService.resolvedSubject(distributor, subject),
                    introductionMailService.resolvedBodyTemplate(distributor, body),
                    introductionMailService.resolveCatalog(distributor, catalogSource, file)
            );
        });
        if (prepared == null) {
            throw DomainException.badRequest("Select at least one connected business");
        }

        List<IntroductionSendResult> results = new ArrayList<>();
        List<UUID> succeeded = new ArrayList<>();
        for (Match match : prepared.matches()) {
            try {
                introductionMailService.send(
                        prepared.distributor(),
                        match.getHostelry(),
                        prepared.subject(),
                        prepared.body(),
                        prepared.catalog()
                );
                succeeded.add(match.getId());
                analyticsService.record(AnalyticsEventType.INTRODUCTION_SENT, userId, match.getId());
                results.add(new IntroductionSendResult(
                        match.getId(),
                        match.getHostelry().getTradeName(),
                        match.getHostelry().getEmail(),
                        true,
                        null
                ));
            } catch (DomainException ex) {
                results.add(new IntroductionSendResult(
                        match.getId(),
                        match.getHostelry().getTradeName(),
                        match.getHostelry().getEmail(),
                        false,
                        ex.getMessage()
                ));
            }
        }
        transactionTemplate.executeWithoutResult(status -> markContacted(succeeded));
        int sent = (int) results.stream().filter(IntroductionSendResult::ok).count();
        String sentTo = results.stream()
                .filter(IntroductionSendResult::ok)
                .map(IntroductionSendResult::sentTo)
                .findFirst()
                .orElse(null);
        return new IntroductionBatchResponse(
                sent,
                results.size() - sent,
                prepared.catalog().attached(),
                prepared.catalog().attached() ? prepared.catalog().filename() : null,
                new MailDeliveryResponse(
                        sentTo,
                        appProperties.getMail().isLocalCapture(),
                        appProperties.getMail().getInboxUrl()
                ),
                results
        );
    }

    private void persistTemplate(Distributor distributor, String subject, String body) {
        if (subject != null && !subject.isBlank()) {
            distributor.setIntroSubject(blankToNull(subject, IntroductionMailService.MAX_SUBJECT));
        }
        if (body != null && !body.isBlank()) {
            distributor.setIntroBody(blankToNull(body, IntroductionMailService.MAX_BODY));
        }
    }

    private void markContacted(List<UUID> matchIds) {
        if (matchIds.isEmpty()) {
            return;
        }
        for (UUID id : matchIds) {
            matchRepository.findById(id).ifPresent(match -> match.setStatus(MatchStatus.CONTACTED));
        }
    }

    private List<Match> resolveRecipients(Distributor distributor, List<UUID> matchIds, UUID groupId) {
        Set<UUID> ids = new LinkedHashSet<>();
        if (matchIds != null) {
            matchIds.stream().filter(id -> id != null).forEach(ids::add);
        }
        if (groupId != null) {
            MailingGroup group = mailingGroupRepository.findWithMembersByIdAndDistributor(groupId, distributor)
                    .orElseThrow(() -> DomainException.notFound("Mailing group not found"));
            group.getMembers().stream().map(Match::getId).forEach(ids::add);
        }
        if (ids.isEmpty()) {
            throw DomainException.badRequest("Select at least one connected business");
        }
        if (ids.size() > MAX_RECIPIENTS) {
            throw DomainException.unprocessable(
                    "TOO_MANY_RECIPIENTS",
                    "You can email at most " + MAX_RECIPIENTS + " businesses at once"
            );
        }
        List<Match> loaded = matchRepository.findWithHostelryByDistributorAndIdIn(distributor, ids);
        if (loaded.size() != ids.size()) {
            throw DomainException.badRequest("One or more businesses do not belong to this distributor");
        }
        List<Match> accepted = loaded.stream()
                .filter(this::isAccepted)
                .sorted(Comparator.comparing(match -> match.getHostelry().getTradeName(), String.CASE_INSENSITIVE_ORDER))
                .toList();
        if (accepted.size() != loaded.size()) {
            throw DomainException.unprocessable(
                    "CONNECTION_NOT_ACCEPTED",
                    "You can only email businesses after accepting the connection"
            );
        }
        return accepted;
    }

    private boolean isAccepted(Match match) {
        return match.getStatus() == MatchStatus.UNLOCKED || match.getStatus() == MatchStatus.CONTACTED;
    }

    private static String blankToNull(String value, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max);
    }

    private record PreparedSend(
            Distributor distributor,
            List<Match> matches,
            String subject,
            String body,
            IntroductionMailService.CatalogAttachment catalog
    ) {
    }
}
