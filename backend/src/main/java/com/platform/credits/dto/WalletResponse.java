package com.platform.credits.dto;

public record WalletResponse(
        int balance,
        int unlockCost,
        int adCost,
        int adDurationDays,
        boolean featuredUnlocksFree
) {
}
