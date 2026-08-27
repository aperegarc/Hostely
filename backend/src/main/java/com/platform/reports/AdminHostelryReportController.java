package com.platform.reports;

import com.platform.common.security.CurrentUser;
import com.platform.reports.dto.AdminHostelryReportResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/reports")
@PreAuthorize("hasRole('ADMIN')")
public class AdminHostelryReportController {

    private final HostelryReportService reportService;
    private final CurrentUser currentUser;

    public AdminHostelryReportController(HostelryReportService reportService, CurrentUser currentUser) {
        this.reportService = reportService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<AdminHostelryReportResponse> list() {
        return reportService.listForAdmin();
    }

    @PostMapping("/{id}/accept")
    public AdminHostelryReportResponse accept(@PathVariable UUID id) {
        return reportService.accept(currentUser.requireUserId(), id);
    }

    @PostMapping("/{id}/reject")
    public AdminHostelryReportResponse reject(@PathVariable UUID id) {
        return reportService.reject(currentUser.requireUserId(), id);
    }
}
