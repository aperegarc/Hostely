package com.platform.hostelries.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record UpsertHostelryRequest(
        @NotBlank String tradeName,
        String legalName,
        String taxId,
        @NotNull UUID establishmentTypeId,
        @NotNull @DecimalMin("-90") @DecimalMax("90") Double latitude,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude,
        String address,
        @NotBlank String city,
        @NotBlank String province,
        @NotBlank String contactName,
        @NotBlank String phone,
        @Email @NotBlank String email,
        @Size(max = 280) String bio
) {
}
