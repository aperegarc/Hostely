package com.platform.reports.dto;

import com.platform.reports.HostelryReportReason;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateHostelryReportRequest(
        @NotNull HostelryReportReason reason,
        @Size(max = 500) String details
) {
}
