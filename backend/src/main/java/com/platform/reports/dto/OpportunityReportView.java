package com.platform.reports.dto;

import com.platform.reports.HostelryReport;
import com.platform.reports.HostelryReportReason;
import com.platform.reports.HostelryReportStatus;

import java.util.UUID;

public record OpportunityReportView(
        UUID id,
        HostelryReportStatus status,
        HostelryReportReason reason
) {
    public static OpportunityReportView from(HostelryReport report) {
        return new OpportunityReportView(report.getId(), report.getStatus(), report.getReason());
    }
}
