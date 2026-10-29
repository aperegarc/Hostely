package com.platform.hostelries;

import com.platform.common.security.CurrentUser;
import com.platform.hostelries.dto.HostelryResponse;
import com.platform.hostelries.dto.InviteDistributorRequest;
import com.platform.hostelries.dto.UpsertHostelryRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/hostelries")
public class HostelryController {

    private final HostelryService hostelryService;
    private final HostelryInviteService hostelryInviteService;
    private final CurrentUser currentUser;

    public HostelryController(
            HostelryService hostelryService,
            HostelryInviteService hostelryInviteService,
            CurrentUser currentUser
    ) {
        this.hostelryService = hostelryService;
        this.hostelryInviteService = hostelryInviteService;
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

    @PostMapping("/me/invites")
    @PreAuthorize("hasRole('HOSTELER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void invite(@Valid @RequestBody InviteDistributorRequest request) {
        hostelryInviteService.invite(currentUser.requireUserId(), request);
    }
}
