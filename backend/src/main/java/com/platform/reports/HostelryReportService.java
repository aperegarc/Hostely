package com.platform.reports;

import com.platform.analytics.AnalyticsEventType;
import com.platform.analytics.AnalyticsService;
import com.platform.common.api.DomainException;
import com.platform.credits.CreditService;
import com.platform.credits.dto.WalletResponse;
import com.platform.hostelries.Hostelry;
import com.platform.hostelries.HostelryRepository;
import com.platform.hostelries.HostelryStatus;
import com.platform.leads.LeadUnlock;
import com.platform.leads.LeadUnlockRepository;
import com.platform.leads.OpportunityService;
import com.platform.leads.dto.PublicOpportunityResponse;
import com.platform.matching.Match;
import com.platform.matching.MatchRepository;
import com.platform.matching.MatchStatus;
import com.platform.reports.dto.AdminHostelryReportResponse;
import com.platform.reports.dto.CreateHostelryReportRequest;
import com.platform.users.User;
import com.platform.users.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class HostelryReportService {

    private final HostelryReportRepository reportRepository;
    private final LeadUnlockRepository leadUnlockRepository;
    private final OpportunityService opportunityService;
    private final CreditService creditService;
    private final UserRepository userRepository;
    private final HostelryRepository hostelryRepository;
    private final MatchRepository matchRepository;
    private final AnalyticsService analyticsService;

    public HostelryReportService(
            HostelryReportRepository reportRepository,
            LeadUnlockRepository leadUnlockRepository,
            OpportunityService opportunityService,
            CreditService creditService,
            UserRepository userRepository,
            HostelryRepository hostelryRepository,
            MatchRepository matchRepository,
            AnalyticsService analyticsService
    ) {
        this.reportRepository = reportRepository;
        this.leadUnlockRepository = leadUnlockRepository;
        this.opportunityService = opportunityService;
        this.creditService = creditService;
        this.userRepository = userRepository;
        this.hostelryRepository = hostelryRepository;
        this.matchRepository = matchRepository;
        this.analyticsService = analyticsService;
    }

    @Transactional
    public PublicOpportunityResponse report(
            UUID userId,
            UUID matchId,
            CreateHostelryReportRequest request
    ) {
        Match match = opportunityService.requireDistributorMatch(userId, matchId);
        if (match.getStatus() != MatchStatus.UNLOCKED && match.getStatus() != MatchStatus.CONTACTED) {
            throw DomainException.unprocessable(
                    "CONNECTION_NOT_ACCEPTED",
                    "Accept the connection before reporting this business"
            );
        }
        LeadUnlock unlock = leadUnlockRepository.findByMatch(match)
                .orElseThrow(() -> DomainException.unprocessable(
                        "CONNECTION_NOT_ACCEPTED",
                        "Accept the connection before reporting this business"
                ));
        if (reportRepository.existsByMatchId(match.getId())) {
            throw DomainException.unprocessable("ALREADY_REPORTED", "This connection was already reported");
        }
        String details = request.details() == null || request.details().isBlank()
                ? null
                : request.details().trim();
        HostelryReport report = new HostelryReport();
        report.setMatch(match);
        report.setUnlock(unlock);
        report.setDistributor(match.getDistributor());
        report.setHostelry(match.getHostelry());
        report.setReason(request.reason());
        report.setDetails(details);
        report.setStatus(HostelryReportStatus.OPEN);
        report.setCreditsSpent(unlock.getCreditsSpent());
        reportRepository.save(report);
        analyticsService.record(AnalyticsEventType.HOSTELRY_REPORTED, userId, match.getId(), Map.of(
                "reason", request.reason().name()
        ));
        return opportunityService.viewDistributorOpportunity(match, userId);
    }

    @Transactional(readOnly = true)
    public List<AdminHostelryReportResponse> listForAdmin() {
        return reportRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(AdminHostelryReportResponse::from)
                .toList();
    }

    @Transactional
    public AdminHostelryReportResponse accept(UUID adminUserId, UUID reportId) {
        HostelryReport report = requireOpen(reportId);
        WalletResponse wallet = creditService.refundUnlock(
                report.getDistributor(),
                report.getMatch(),
                report.getCreditsSpent(),
                "Refund after confirmed ghost report"
        );
        Hostelry hostelry = report.getHostelry();
        hostelry.setStatus(HostelryStatus.SUSPENDED);
        hostelryRepository.saveAndFlush(hostelry);
        for (Match other : matchRepository.findByHostelryIdOrderByCreatedAtDesc(hostelry.getId())) {
            if (other.getStatus() == MatchStatus.OPEN) {
                matchRepository.delete(other);
            } else if (other.getStatus() == MatchStatus.INTERESTED) {
                other.setStatus(MatchStatus.CLOSED);
            }
        }
        resolve(report, HostelryReportStatus.ACCEPTED, adminUserId);
        analyticsService.record(AnalyticsEventType.HOSTELRY_REPORT_ACCEPTED, adminUserId, report.getId(), Map.of(
                "credits", report.getCreditsSpent()
        ));
        return AdminHostelryReportResponse.from(report, wallet.balance());
    }

    @Transactional
    public AdminHostelryReportResponse reject(UUID adminUserId, UUID reportId) {
        HostelryReport report = requireOpen(reportId);
        resolve(report, HostelryReportStatus.REJECTED, adminUserId);
        analyticsService.record(AnalyticsEventType.HOSTELRY_REPORT_REJECTED, adminUserId, report.getId());
        return AdminHostelryReportResponse.from(report);
    }

    private HostelryReport requireOpen(UUID reportId) {
        HostelryReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> DomainException.notFound("Report not found"));
        if (report.getStatus() != HostelryReportStatus.OPEN) {
            throw DomainException.unprocessable("REPORT_ALREADY_RESOLVED", "This report was already resolved");
        }
        return report;
    }

    private void resolve(HostelryReport report, HostelryReportStatus status, UUID adminUserId) {
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> DomainException.notFound("User not found"));
        report.setStatus(status);
        report.setResolvedAt(Instant.now());
        report.setResolvedBy(admin);
    }
}
