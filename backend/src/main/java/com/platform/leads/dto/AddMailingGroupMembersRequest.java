package com.platform.leads.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.UUID;

public record AddMailingGroupMembersRequest(
        @NotEmpty List<UUID> matchIds
) {
}
