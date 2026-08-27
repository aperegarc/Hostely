package com.platform.needs;

import com.platform.common.security.CurrentUser;
import com.platform.needs.dto.NeedResponse;
import com.platform.needs.dto.UpsertNeedRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/v1/needs")
@PreAuthorize("hasRole('HOSTELER')")
public class NeedController {

    private final NeedService needService;
    private final CurrentUser currentUser;

    public NeedController(NeedService needService, CurrentUser currentUser) {
        this.needService = needService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<NeedResponse> list() {
        return needService.listMine(currentUser.requireUserId());
    }

    @GetMapping("/me")
    public List<NeedResponse> me() {
        return list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NeedResponse create(@Valid @RequestBody UpsertNeedRequest request) {
        return needService.create(currentUser.requireUserId(), request);
    }

    @PutMapping("/{id}")
    public NeedResponse update(@PathVariable UUID id, @Valid @RequestBody UpsertNeedRequest request) {
        return needService.update(currentUser.requireUserId(), id, request);
    }

    @PostMapping("/{id}/activate")
    public NeedResponse activate(@PathVariable UUID id) {
        return needService.activate(currentUser.requireUserId(), id);
    }

    @PostMapping("/{id}/close")
    public NeedResponse close(@PathVariable UUID id) {
        return needService.close(currentUser.requireUserId(), id);
    }
}
