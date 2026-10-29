package com.platform.distributors;

import com.platform.common.api.DomainException;
import com.platform.common.security.CurrentUser;
import com.platform.distributors.dto.DistributorResponse;
import com.platform.leads.OpportunityService;
import com.platform.users.Role;
import com.platform.users.User;
import com.platform.users.UserRepository;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/distributors")
public class DistributorCatalogController {

    private final DistributorService distributorService;
    private final DistributorRepository distributorRepository;
    private final CatalogStorageService catalogStorageService;
    private final OpportunityService opportunityService;
    private final UserRepository userRepository;
    private final CurrentUser currentUser;

    public DistributorCatalogController(
            DistributorService distributorService,
            DistributorRepository distributorRepository,
            CatalogStorageService catalogStorageService,
            OpportunityService opportunityService,
            UserRepository userRepository,
            CurrentUser currentUser
    ) {
        this.distributorService = distributorService;
        this.distributorRepository = distributorRepository;
        this.catalogStorageService = catalogStorageService;
        this.opportunityService = opportunityService;
        this.userRepository = userRepository;
        this.currentUser = currentUser;
    }

    @PostMapping(value = "/me/catalog", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('DISTRIBUTOR')")
    @Transactional
    public DistributorResponse uploadMine(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "publicCatalog", defaultValue = "true") boolean publicCatalog
    ) {
        Distributor distributor = distributorService.requireMine(currentUser.requireUserId());
        catalogStorageService.deleteQuietly(distributor.getCatalogPdfStorageKey());
        String key = catalogStorageService.storePdf(file);
        distributor.setCatalogPdfStorageKey(key);
        distributor.setCatalogPdfOriginalName(
                file.getOriginalFilename() == null ? "catalogo.pdf" : file.getOriginalFilename()
        );
        distributor.setCatalogPdfPublic(publicCatalog);
        return DistributorResponse.from(distributorRepository.save(distributor));
    }

    @DeleteMapping("/me/catalog")
    @PreAuthorize("hasRole('DISTRIBUTOR')")
    @Transactional
    public DistributorResponse deleteMine() {
        Distributor distributor = distributorService.requireMine(currentUser.requireUserId());
        catalogStorageService.deleteQuietly(distributor.getCatalogPdfStorageKey());
        distributor.setCatalogPdfStorageKey(null);
        distributor.setCatalogPdfOriginalName(null);
        distributor.setCatalogPdfPublic(false);
        return DistributorResponse.from(distributorRepository.save(distributor));
    }

    @GetMapping("/{id}/catalog")
    @Transactional(readOnly = true)
    public ResponseEntity<Resource> download(@PathVariable UUID id) {
        Distributor distributor = distributorRepository.findById(id)
                .orElseThrow(() -> DomainException.notFound("Distributor not found"));
        if (!distributor.hasCatalogPdf()) {
            throw DomainException.notFound("No catalog uploaded");
        }
        UUID userId = currentUser.requireUserId();
        User user = userRepository.findById(userId).orElseThrow(() -> DomainException.notFound("User not found"));
        boolean allowed = user.getRole() == Role.ADMIN
                || opportunityService.canViewCatalog(userId, distributor);
        if (!allowed) {
            throw DomainException.forbidden("El catálogo es privado hasta que se acepta la conexión");
        }
        Resource resource = catalogStorageService.load(distributor.getCatalogPdfStorageKey());
        String filename = distributor.getCatalogPdfOriginalName() == null
                ? "catalogo.pdf"
                : distributor.getCatalogPdfOriginalName();
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename*=UTF-8''" + encoded)
                .body(resource);
    }
}
