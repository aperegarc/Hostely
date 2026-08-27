package com.platform.reports;

import com.platform.common.security.CurrentUser;
import com.platform.leads.dto.PublicOpportunityResponse;
import com.platform.reports.dto.CreateHostelryReportRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/distributor/opportunities")
@PreAuthorize("hasRole('DISTRIBUTOR')")
public class HostelryReportController {

    private final HostelryReportService reportService;
    private final CurrentUser currentUser;

    public HostelryReportController(HostelryReportService reportService, CurrentUser currentUser) {
        this.reportService = reportService;
        this.currentUser = currentUser;
    }

    @PostMapping("/{id}/report")
    public PublicOpportunityResponse report(
            @PathVariable UUID id,
            @Valid @RequestBody CreateHostelryReportRequest request
    ) {
        return reportService.report(currentUser.requireUserId(), id, request);
    }
}
