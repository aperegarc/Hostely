package com.platform.promotions;

import com.platform.common.security.CurrentUser;
import com.platform.promotions.dto.HostelryPromotionResponse;
import com.platform.promotions.dto.PromotionResponse;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class PromotionController {

    private final PromotionService promotionService;
    private final CurrentUser currentUser;

    public PromotionController(PromotionService promotionService, CurrentUser currentUser) {
        this.promotionService = promotionService;
        this.currentUser = currentUser;
    }

    @GetMapping("/distributor/promotions")
    @PreAuthorize("hasRole('DISTRIBUTOR')")
    public List<PromotionResponse> mine() {
        return promotionService.listMine(currentUser.requireUserId());
    }

    @PostMapping(value = "/distributor/promotions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('DISTRIBUTOR')")
    public PromotionResponse publish(
            @RequestParam("headline") String headline,
            @RequestParam(value = "body", required = false) String body,
            @RequestParam(value = "categoryId", required = false) UUID categoryId,
            @RequestParam(value = "file", required = false) MultipartFile file
    ) {
        return promotionService.publish(currentUser.requireUserId(), headline, body, categoryId, file);
    }

    @PostMapping("/distributor/promotions/{id}/pause")
    @PreAuthorize("hasRole('DISTRIBUTOR')")
    public PromotionResponse pause(@PathVariable UUID id) {
        return promotionService.pause(currentUser.requireUserId(), id);
    }

    @GetMapping("/distributor/promotions/{id}/image")
    @PreAuthorize("hasRole('DISTRIBUTOR')")
    public ResponseEntity<Resource> distributorImage(@PathVariable UUID id) {
        return image(promotionService.imageForDistributor(currentUser.requireUserId(), id));
    }

    @GetMapping("/hostelries/me/promotions")
    @PreAuthorize("hasRole('HOSTELER')")
    public List<HostelryPromotionResponse> forHostelero() {
        return promotionService.listForHostelero(currentUser.requireUserId());
    }

    @GetMapping("/hostelries/me/promotions/{id}/image")
    @PreAuthorize("hasRole('HOSTELER')")
    public ResponseEntity<Resource> hosteleroImage(@PathVariable UUID id) {
        return image(promotionService.imageForHostelero(currentUser.requireUserId(), id));
    }

    private ResponseEntity<Resource> image(PromotionService.ImageResource image) {
        return ResponseEntity.ok().contentType(image.mediaType()).body(image.resource());
    }
}
