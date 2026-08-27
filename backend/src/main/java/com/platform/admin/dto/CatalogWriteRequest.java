package com.platform.admin.dto;

import jakarta.validation.constraints.NotBlank;

public record CatalogWriteRequest(@NotBlank String code, @NotBlank String name, Boolean active) {
}
