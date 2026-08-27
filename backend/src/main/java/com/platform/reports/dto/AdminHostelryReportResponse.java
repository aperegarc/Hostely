package com.platform.reports.dto;

import com.platform.distributors.Distributor;
import com.platform.hostelries.Hostelry;
import com.platform.leads.dto.HostelryContactResponse;
import com.platform.reports.HostelryReport;
import com.platform.reports.HostelryReportReason;
import com.platform.reports.HostelryReportStatus;

import java.time.Instant;
import java.util.UUID;

public record AdminHostelryReportResponse(
        UUID id,
        HostelryReportStatus status,
        HostelryReportReason reason,
        String details,
        int creditsToRefund,
        Instant createdAt,
        Instant resolvedAt,
        UUID matchId,
        UUID hostelryId,
        String hostelryName,
        String hostelryCity,
        String hosteleroEmail,
        UUID distributorId,
        String distributorName,
        String distributorEmail,
        HostelryContactResponse contact,
        Integer walletBalance
) {
    public static AdminHostelryReportResponse from(HostelryReport report) {
        return from(report, null);
    }

    public static AdminHostelryReportResponse from(HostelryReport report, Integer walletBalance) {
        Hostelry hostelry = report.getHostelry();
        Distributor distributor = report.getDistributor();
        return new AdminHostelryReportResponse(
                report.getId(),
                report.getStatus(),
                report.getReason(),
                report.getDetails(),
                report.getCreditsSpent(),
                report.getCreatedAt(),
                report.getResolvedAt(),
                report.getMatch().getId(),
                hostelry.getId(),
                hostelry.getTradeName(),
                hostelry.getCity(),
                hostelry.getEmail(),
                distributor.getId(),
                distributor.getCompanyName(),
                distributor.getEmail(),
                HostelryContactResponse.from(hostelry),
                walletBalance
        );
    }
}
