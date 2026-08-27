package com.platform.leads;

import com.platform.common.security.CurrentUser;
import com.platform.leads.dto.HostelryMatchResponse;
import com.platform.ratings.dto.SubmitRatingRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/hostelries/me/matches")
@PreAuthorize("hasRole('HOSTELER')")
public class HostelryMatchController {

    private final OpportunityService opportunityService;
    private final CurrentUser currentUser;

    public HostelryMatchController(OpportunityService opportunityService, CurrentUser currentUser) {
        this.opportunityService = opportunityService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<HostelryMatchResponse> list() {
        return opportunityService.listHostelryMatches(currentUser.requireUserId());
    }

    @GetMapping("/{id}")
    public HostelryMatchResponse get(@PathVariable UUID id) {
        return opportunityService.getHostelryMatch(currentUser.requireUserId(), id);
    }

    @PostMapping("/{id}/interest")
    public HostelryMatchResponse interest(@PathVariable UUID id) {
        return opportunityService.expressHosteleroInterest(currentUser.requireUserId(), id);
    }

    @PostMapping("/{id}/rating")
    public HostelryMatchResponse rate(@PathVariable UUID id, @Valid @RequestBody SubmitRatingRequest request) {
        return opportunityService.rateAsHostelero(currentUser.requireUserId(), id, request.score());
    }
}
