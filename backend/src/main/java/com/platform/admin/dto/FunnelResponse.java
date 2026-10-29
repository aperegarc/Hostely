package com.platform.admin.dto;

public record FunnelResponse(
        long registered,
        long businesses,
        long needs,
        long coverage,
        long matches,
        long interests,
        long unlocks,
        long purchases,
        long invites,
        long reminders,
        long dealsWon,
        long dealsLost,
        long interestLimitHits
) {
}
