package com.platform.leads;

import com.platform.common.security.CurrentUser;
import com.platform.leads.dto.ConnectedClientResponse;
import com.platform.leads.dto.IntroductionBatchResponse;
import com.platform.leads.dto.IntroductionTemplateResponse;
import com.platform.leads.dto.PublicOpportunityResponse;
import com.platform.leads.dto.SaveIntroductionTemplateRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/distributor/introductions")
@PreAuthorize("hasRole('DISTRIBUTOR')")
public class IntroductionController {

    private final IntroductionService introductionService;
    private final CurrentUser currentUser;

    public IntroductionController(IntroductionService introductionService, CurrentUser currentUser) {
        this.introductionService = introductionService;
        this.currentUser = currentUser;
    }

    @GetMapping("/template")
    public IntroductionTemplateResponse template() {
        return introductionService.template(currentUser.requireUserId());
    }

    @PutMapping("/template")
    public IntroductionTemplateResponse saveTemplate(@Valid @RequestBody SaveIntroductionTemplateRequest request) {
        return introductionService.saveTemplate(currentUser.requireUserId(), request);
    }

    @GetMapping("/recipients")
    public List<ConnectedClientResponse> recipients() {
        return introductionService.recipients(currentUser.requireUserId());
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public IntroductionBatchResponse send(
            @RequestParam(value = "matchIds", required = false) List<UUID> matchIds,
            @RequestParam(value = "groupId", required = false) UUID groupId,
            @RequestParam(value = "subject", required = false) String subject,
            @RequestParam(value = "body", required = false) String body,
            @RequestParam(value = "saveAsDefault", defaultValue = "false") boolean saveAsDefault,
            @RequestParam(value = "catalogSource", defaultValue = "PROFILE") CatalogSource catalogSource,
            @RequestParam(value = "file", required = false) MultipartFile file
    ) {
        return introductionService.send(
                currentUser.requireUserId(),
                matchIds,
                groupId,
                subject,
                body,
                saveAsDefault,
                catalogSource,
                file
        );
    }

    @PostMapping(value = "/{matchId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public PublicOpportunityResponse sendOne(
            @PathVariable UUID matchId,
            @RequestParam(value = "subject", required = false) String subject,
            @RequestParam(value = "body", required = false) String body,
            @RequestParam(value = "saveAsDefault", defaultValue = "false") boolean saveAsDefault,
            @RequestParam(value = "catalogSource", defaultValue = "PROFILE") CatalogSource catalogSource,
            @RequestParam(value = "file", required = false) MultipartFile file
    ) {
        return introductionService.sendOne(
                currentUser.requireUserId(),
                matchId,
                subject,
                body,
                saveAsDefault,
                catalogSource,
                file
        );
    }
}
