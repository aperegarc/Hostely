package com.platform.leads;

import com.platform.common.security.CurrentUser;
import com.platform.leads.dto.AddMailingGroupMembersRequest;
import com.platform.leads.dto.MailingGroupResponse;
import com.platform.leads.dto.UpsertMailingGroupRequest;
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
@RequestMapping("/api/v1/distributor/mailing-groups")
@PreAuthorize("hasRole('DISTRIBUTOR')")
public class MailingGroupController {

    private final MailingGroupService mailingGroupService;
    private final CurrentUser currentUser;

    public MailingGroupController(MailingGroupService mailingGroupService, CurrentUser currentUser) {
        this.mailingGroupService = mailingGroupService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<MailingGroupResponse> list() {
        return mailingGroupService.list(currentUser.requireUserId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MailingGroupResponse create(@Valid @RequestBody UpsertMailingGroupRequest request) {
        return mailingGroupService.create(currentUser.requireUserId(), request);
    }

    @PutMapping("/{id}")
    public MailingGroupResponse rename(@PathVariable UUID id, @Valid @RequestBody UpsertMailingGroupRequest request) {
        return mailingGroupService.rename(currentUser.requireUserId(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        mailingGroupService.delete(currentUser.requireUserId(), id);
    }

    @PostMapping("/{id}/members")
    public MailingGroupResponse addMembers(
            @PathVariable UUID id,
            @Valid @RequestBody AddMailingGroupMembersRequest request
    ) {
        return mailingGroupService.addMembers(currentUser.requireUserId(), id, request);
    }

    @DeleteMapping("/{id}/members/{matchId}")
    public MailingGroupResponse removeMember(@PathVariable UUID id, @PathVariable UUID matchId) {
        return mailingGroupService.removeMember(currentUser.requireUserId(), id, matchId);
    }
}
