package com.platform.distributors.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateProductRequest(@NotBlank String name, @NotNull UUID categoryId) {
}
