package com.platform.credits.dto;

import com.platform.credits.CreditPackage;

import java.util.UUID;

public record CreditPackageResponse(UUID id, String name, int credits) {
    public static CreditPackageResponse from(CreditPackage pack) {
        return new CreditPackageResponse(pack.getId(), pack.getName(), pack.getCredits());
    }
}
