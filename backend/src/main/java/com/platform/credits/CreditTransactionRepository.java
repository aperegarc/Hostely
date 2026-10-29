package com.platform.credits;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CreditTransactionRepository extends JpaRepository<CreditTransaction, UUID> {

    List<CreditTransaction> findByWalletIdOrderByCreatedAtDesc(UUID walletId);

    boolean existsByWalletIdAndType(UUID walletId, CreditTransactionType type);
}
