package com.platform.distributors.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record UpsertDistributorRequest(
        @NotBlank String companyName,
        String taxId,
        @NotBlank String contactName,
        @NotBlank String phone,
        @Email @NotBlank String email,
        String address,
        String city,
        String province,
        @NotNull Boolean acceptingOpportunities,
        @NotEmpty List<UUID> categoryIds,
        @NotEmpty List<UUID> establishmentTypeIds,
        @Size(max = 1000) String commercialDescription,
        Boolean catalogPdfPublic
) {
}
