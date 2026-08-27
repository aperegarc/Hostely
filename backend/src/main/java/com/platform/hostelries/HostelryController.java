package com.platform.hostelries;

import com.platform.common.security.CurrentUser;
import com.platform.hostelries.dto.HostelryResponse;
import com.platform.hostelries.dto.UpsertHostelryRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/hostelries")
public class HostelryController {

    private final HostelryService hostelryService;
    private final CurrentUser currentUser;

    public HostelryController(HostelryService hostelryService, CurrentUser currentUser) {
        this.hostelryService = hostelryService;
        this.currentUser = currentUser;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('HOSTELER')")
    public HostelryResponse me() {
        return hostelryService.getMine(currentUser.requireUserId());
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('HOSTELER')")
    public HostelryResponse upsert(@Valid @RequestBody UpsertHostelryRequest request) {
        return hostelryService.upsertMine(currentUser.requireUserId(), request);
    }
}
