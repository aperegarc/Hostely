package com.platform.hostelries.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Locale;
import java.util.UUID;

public record UpsertHostelryRequest(
        @NotBlank @Size(max = 200) String tradeName,
        @Size(max = 200) String legalName,
        @Size(max = 32) String taxId,
        @NotNull UUID establishmentTypeId,
        @NotNull @DecimalMin("-90") @DecimalMax("90") Double latitude,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude,
        @Size(max = 300) String address,
        @NotBlank @Size(max = 120) String city,
        @NotBlank @Size(max = 120) String province,
        @NotBlank @Size(max = 200) String contactName,
        @NotBlank @Size(max = 40) String phone,
        @NotBlank
        @Size(max = 320)
        @Pattern(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$", message = "must be a well-formed email address")
        String email,
        @Size(max = 280) String bio
) {
    public UpsertHostelryRequest {
        tradeName = trim(tradeName);
        legalName = blankToNull(legalName);
        taxId = blankToNull(taxId);
        address = blankToNull(address);
        city = trim(city);
        province = trim(province);
        contactName = trim(contactName);
        phone = trim(phone);
        email = normalizeEmail(email);
        bio = blankToNull(bio);
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static String normalizeEmail(String value) {
        if (value == null) {
            return null;
        }
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
