package com.platform.leads;

import com.platform.common.security.CurrentUser;
import com.platform.hostelries.HostelryMediaService;
import com.platform.leads.dto.PublicOpportunityResponse;
import com.platform.leads.dto.RecordOutcomeRequest;
import com.platform.ratings.dto.SubmitRatingRequest;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/api/v1/distributor/opportunities")
@PreAuthorize("hasRole('DISTRIBUTOR')")
public class OpportunityController {

    private final OpportunityService opportunityService;
    private final HostelryMediaService hostelryMediaService;
    private final CurrentUser currentUser;

    public OpportunityController(
            OpportunityService opportunityService,
            HostelryMediaService hostelryMediaService,
            CurrentUser currentUser
    ) {
        this.opportunityService = opportunityService;
        this.hostelryMediaService = hostelryMediaService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<PublicOpportunityResponse> list() {
        return opportunityService.listOpportunities(currentUser.requireUserId());
    }

    @GetMapping("/{id}")
    public PublicOpportunityResponse get(@PathVariable UUID id) {
        return opportunityService.getOpportunity(currentUser.requireUserId(), id);
    }

    @PostMapping("/{id}/introduce")
    public PublicOpportunityResponse introduce(@PathVariable UUID id) {
        return opportunityService.sendIntroduction(currentUser.requireUserId(), id);
    }

    @PostMapping("/{id}/outcome")
    public PublicOpportunityResponse outcome(@PathVariable UUID id, @RequestBody RecordOutcomeRequest request) {
        return opportunityService.recordOutcome(currentUser.requireUserId(), id, request.outcome());
    }

    @PostMapping("/{id}/rating")
    public PublicOpportunityResponse rate(@PathVariable UUID id, @Valid @RequestBody SubmitRatingRequest request) {
        return opportunityService.rateAsDistributor(currentUser.requireUserId(), id, request.score());
    }

    @GetMapping("/{id}/media/avatar")
    public ResponseEntity<Resource> avatar(@PathVariable UUID id) {
        return image(hostelryMediaService.avatarForDistributor(
                currentUser.requireUserId(),
                opportunityService.requireDistributorMatch(currentUser.requireUserId(), id).getHostelry().getId()
        ));
    }

    @GetMapping("/{id}/media/cover")
    public ResponseEntity<Resource> cover(@PathVariable UUID id) {
        return image(hostelryMediaService.coverForDistributor(
                currentUser.requireUserId(),
                opportunityService.requireDistributorMatch(currentUser.requireUserId(), id).getHostelry().getId()
        ));
    }

    @GetMapping("/{id}/media/photos/{photoId}")
    public ResponseEntity<Resource> photo(@PathVariable UUID id, @PathVariable UUID photoId) {
        return image(hostelryMediaService.photoForDistributor(
                currentUser.requireUserId(),
                opportunityService.requireDistributorMatch(currentUser.requireUserId(), id).getHostelry().getId(),
                photoId
        ));
    }

    private ResponseEntity<Resource> image(HostelryMediaService.ImageResource image) {
        return ResponseEntity.ok().contentType(image.mediaType()).body(image.resource());
    }
}
