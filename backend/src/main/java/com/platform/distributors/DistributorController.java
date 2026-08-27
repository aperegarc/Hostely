package com.platform.distributors;

import com.platform.common.security.CurrentUser;
import com.platform.distributors.dto.DistributorResponse;
import com.platform.distributors.dto.UpsertDistributorRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/distributors")
public class DistributorController {

    private final DistributorService distributorService;
    private final CurrentUser currentUser;

    public DistributorController(DistributorService distributorService, CurrentUser currentUser) {
        this.distributorService = distributorService;
        this.currentUser = currentUser;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('DISTRIBUTOR')")
    public DistributorResponse me() {
        return distributorService.getMine(currentUser.requireUserId());
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('DISTRIBUTOR')")
    public DistributorResponse upsert(@Valid @RequestBody UpsertDistributorRequest request) {
        return distributorService.upsertMine(currentUser.requireUserId(), request);
    }
}
