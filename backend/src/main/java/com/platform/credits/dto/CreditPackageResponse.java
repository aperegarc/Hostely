package com.platform.credits.dto;

import com.platform.credits.CreditPackage;

import java.util.UUID;

public record CreditPackageResponse(UUID id, String name, int credits, int priceCents) {
    public static CreditPackageResponse from(CreditPackage pack) {
        return new CreditPackageResponse(pack.getId(), pack.getName(), pack.getCredits(), pack.getPriceCents());
    }
}
