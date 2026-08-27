package com.platform.leads.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpsertMailingGroupRequest(
        @NotBlank @Size(max = 120) String name
) {
}
