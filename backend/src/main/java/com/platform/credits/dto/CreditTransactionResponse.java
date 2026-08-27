package com.platform.credits.dto;

import com.platform.credits.CreditTransaction;
import com.platform.credits.CreditTransactionType;

import java.time.Instant;
import java.util.UUID;

public record CreditTransactionResponse(
        UUID id,
        CreditTransactionType type,
        int amount,
        int balanceAfter,
        String reference,
        UUID matchId,
        Instant createdAt
) {
    public static CreditTransactionResponse from(CreditTransaction tx) {
        return new CreditTransactionResponse(
                tx.getId(),
                tx.getType(),
                tx.getAmount(),
                tx.getBalanceAfter(),
                tx.getReference(),
                tx.getMatch() == null ? null : tx.getMatch().getId(),
                tx.getCreatedAt()
        );
    }
}
