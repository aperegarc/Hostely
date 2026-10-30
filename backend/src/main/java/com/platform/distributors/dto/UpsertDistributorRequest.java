package com.platform.distributors.dto;

import com.platform.distributors.LeadTime;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public record UpsertDistributorRequest(
        @NotBlank @Size(max = 200) String companyName,
        @Size(max = 32) String taxId,
        @NotBlank @Size(max = 200) String contactName,
        @NotBlank @Size(max = 40) String phone,
        @NotBlank
        @Size(max = 320)
        @Pattern(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$", message = "must be a well-formed email address")
        String email,
        @Size(max = 300) String address,
        @Size(max = 120) String city,
        @Size(max = 120) String province,
        @NotNull Boolean acceptingOpportunities,
        @NotEmpty List<UUID> categoryIds,
        @NotEmpty List<UUID> establishmentTypeIds,
        @Size(max = 1000) String commercialDescription,
        Boolean catalogPdfPublic,
        List<DayOfWeek> deliveryDays,
        @Min(0) @Max(100000) Integer minOrderEuros,
        LeadTime leadTime
) {
    public UpsertDistributorRequest {
        companyName = trim(companyName);
        taxId = blankToNull(taxId);
        contactName = trim(contactName);
        phone = trim(phone);
        email = normalizeEmail(email);
        address = blankToNull(address);
        city = blankToNull(city);
        province = blankToNull(province);
        commercialDescription = blankToNull(commercialDescription);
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
