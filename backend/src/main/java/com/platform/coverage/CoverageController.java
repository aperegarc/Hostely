package com.platform.coverage;

import com.platform.common.security.CurrentUser;
import com.platform.coverage.dto.CoverageAreaResponse;
import com.platform.coverage.dto.UpsertCoverageRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/distributor/coverage")
@PreAuthorize("hasRole('DISTRIBUTOR')")
public class CoverageController {

    private final CoverageService coverageService;
    private final CurrentUser currentUser;

    public CoverageController(CoverageService coverageService, CurrentUser currentUser) {
        this.coverageService = coverageService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<CoverageAreaResponse> list() {
        return coverageService.listMine(currentUser.requireUserId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CoverageAreaResponse create(@Valid @RequestBody UpsertCoverageRequest request) {
        return coverageService.create(currentUser.requireUserId(), request);
    }

    @PutMapping("/{id}")
    public CoverageAreaResponse update(@PathVariable UUID id, @Valid @RequestBody UpsertCoverageRequest request) {
        return coverageService.update(currentUser.requireUserId(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        coverageService.delete(currentUser.requireUserId(), id);
    }

    @PostMapping("/{id}/activate")
    public CoverageAreaResponse activate(@PathVariable UUID id) {
        return coverageService.activate(currentUser.requireUserId(), id, true);
    }

    @PostMapping("/{id}/deactivate")
    public CoverageAreaResponse deactivate(@PathVariable UUID id) {
        return coverageService.activate(currentUser.requireUserId(), id, false);
    }
}
