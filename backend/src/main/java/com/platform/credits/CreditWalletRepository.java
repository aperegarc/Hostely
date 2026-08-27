package com.platform.credits;

import com.platform.distributors.Distributor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;

public interface CreditWalletRepository extends JpaRepository<CreditWallet, UUID> {

    Optional<CreditWallet> findByDistributor(Distributor distributor);

    Optional<CreditWallet> findByDistributorId(UUID distributorId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM CreditWallet w WHERE w.distributor.id = :distributorId")
    Optional<CreditWallet> findByDistributorIdForUpdate(@Param("distributorId") UUID distributorId);
}
