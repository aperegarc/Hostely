package com.platform.credits;

import com.platform.analytics.AnalyticsEventType;
import com.platform.analytics.AnalyticsService;
import com.platform.common.api.DomainException;
import com.platform.common.config.AppProperties;
import com.platform.credits.dto.CreditPackageResponse;
import com.platform.credits.dto.CreditTransactionResponse;
import com.platform.credits.dto.WalletResponse;
import com.platform.distributors.Distributor;
import com.platform.distributors.DistributorCreatedEvent;
import com.platform.distributors.DistributorRepository;
import com.platform.distributors.DistributorService;
import com.platform.distributors.DistributorStatus;
import com.platform.hostelries.HostelryStatus;
import com.platform.users.UserStatus;
import com.platform.promotions.PromotionRepository;
import com.platform.promotions.PromotionStatus;
import com.platform.leads.LeadUnlock;
import com.platform.leads.LeadUnlockRepository;
import com.platform.leads.OpportunityService;
import com.platform.leads.dto.PublicOpportunityResponse;
import com.platform.matching.Match;
import com.platform.matching.MatchStatus;
import com.platform.notify.MarketplaceMailService;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CreditService {

    private final CreditWalletRepository walletRepository;
    private final CreditTransactionRepository transactionRepository;
    private final CreditPackageRepository packageRepository;
    private final LeadUnlockRepository leadUnlockRepository;
    private final DistributorService distributorService;
    private final DistributorRepository distributorRepository;
    private final OpportunityService opportunityService;
    private final AppProperties appProperties;
    private final AnalyticsService analyticsService;
    private final PromotionRepository promotionRepository;
    private final MarketplaceMailService marketplaceMailService;
    private final CreditPurchaseRepository purchaseRepository;

    public CreditService(
            CreditWalletRepository walletRepository,
            CreditTransactionRepository transactionRepository,
            CreditPackageRepository packageRepository,
            LeadUnlockRepository leadUnlockRepository,
            DistributorService distributorService,
            DistributorRepository distributorRepository,
            OpportunityService opportunityService,
            AppProperties appProperties,
            AnalyticsService analyticsService,
            PromotionRepository promotionRepository,
            MarketplaceMailService marketplaceMailService,
            CreditPurchaseRepository purchaseRepository
    ) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.packageRepository = packageRepository;
        this.leadUnlockRepository = leadUnlockRepository;
        this.distributorService = distributorService;
        this.distributorRepository = distributorRepository;
        this.opportunityService = opportunityService;
        this.appProperties = appProperties;
        this.analyticsService = analyticsService;
        this.promotionRepository = promotionRepository;
        this.marketplaceMailService = marketplaceMailService;
        this.purchaseRepository = purchaseRepository;
    }

    @Transactional
    public WalletResponse getWallet(UUID userId) {
        Distributor distributor = distributorService.requireMine(userId);
        CreditWallet wallet = getOrCreate(distributor);
        return toWallet(wallet);
    }

    @Transactional(readOnly = true)
    public List<CreditTransactionResponse> listTransactions(UUID userId) {
        Distributor distributor = distributorService.requireMine(userId);
        CreditWallet wallet = walletRepository.findByDistributor(distributor)
                .orElseThrow(() -> DomainException.notFound("Wallet not found"));
        return transactionRepository.findByWalletIdOrderByCreatedAtDesc(wallet.getId()).stream()
                .map(CreditTransactionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CreditPackageResponse> listPackages() {
        return packageRepository.findByActiveTrueOrderByCreditsAsc().stream()
                .map(CreditPackageResponse::from)
                .toList();
    }

    @Transactional
    public PublicOpportunityResponse unlock(UUID userId, UUID matchId) {
        Match match = opportunityService.requireDistributorMatch(userId, matchId);
        if (leadUnlockRepository.existsByMatch(match)
                || match.getStatus() == MatchStatus.UNLOCKED
                || match.getStatus() == MatchStatus.CONTACTED) {
            return opportunityService.viewDistributorOpportunity(match, userId);
        }
        if (match.getHostelry().getStatus() == HostelryStatus.SUSPENDED) {
            throw DomainException.unprocessable("HOSTELRY_SUSPENDED", "This business is no longer active");
        }
        if (match.getDistributor().getStatus() != DistributorStatus.ACTIVE) {
            throw DomainException.unprocessable("DISTRIBUTOR_SUSPENDED", "This distributor account is suspended");
        }
        if (match.getDistributor().getUser().getStatus() != UserStatus.ACTIVE) {
            throw DomainException.unprocessable("DISTRIBUTOR_SUSPENDED", "This distributor account is suspended");
        }
        if (!match.hasActiveNeed()) {
            throw DomainException.badRequest("La necesidad no está activa");
        }
        if (match.getStatus() != MatchStatus.INTERESTED) {
            throw DomainException.unprocessable(
                    "HOSTELERO_NOT_INTERESTED",
                    "Wait until the hostelero shows interest before spending credits"
            );
        }
        int cost = unlockCostFor(match.getDistributor());
        CreditWallet wallet = walletRepository.findByDistributorIdForUpdate(match.getDistributor().getId())
                .orElseGet(() -> getOrCreate(match.getDistributor()));
        if (leadUnlockRepository.existsByMatch(match)
                || match.getStatus() == MatchStatus.UNLOCKED
                || match.getStatus() == MatchStatus.CONTACTED) {
            return opportunityService.viewDistributorOpportunity(match, userId);
        }
        if (cost > 0 && wallet.getBalance() < cost) {
            throw DomainException.unprocessable("INSUFFICIENT_CREDITS", "Not enough credits to unlock this contact");
        }
        if (cost > 0) {
            wallet.setBalance(wallet.getBalance() - cost);
            walletRepository.save(wallet);

            CreditTransaction tx = new CreditTransaction();
            tx.setWallet(wallet);
            tx.setType(CreditTransactionType.UNLOCK);
            tx.setAmount(-cost);
            tx.setBalanceAfter(wallet.getBalance());
            tx.setReference("Unlock match " + match.getId());
            tx.setMatch(match);
            transactionRepository.save(tx);
        }

        LeadUnlock unlock = new LeadUnlock();
        unlock.setMatch(match);
        unlock.setDistributor(match.getDistributor());
        unlock.setCreditsSpent(cost);
        try {
            leadUnlockRepository.saveAndFlush(unlock);
        } catch (DataIntegrityViolationException ignored) {
            return opportunityService.viewDistributorOpportunity(match, userId);
        }

        match.setStatus(MatchStatus.UNLOCKED);
        analyticsService.record(AnalyticsEventType.LEAD_UNLOCKED, userId, match.getId());
        marketplaceMailService.notifyHosteleroOfUnlock(match);
        return opportunityService.viewDistributorOpportunity(match, userId);
    }

    @Transactional
    public void fulfillStripePurchase(String stripeSessionId) {
        CreditPurchase purchase = purchaseRepository.findByStripeSessionId(stripeSessionId)
                .orElse(null);
        if (purchase == null || purchase.getStatus() == CreditPurchaseStatus.PAID) {
            return;
        }
        CreditWallet wallet = walletRepository.findByDistributorIdForUpdate(purchase.getDistributor().getId())
                .orElseGet(() -> getOrCreate(purchase.getDistributor()));
        if (purchase.getStatus() == CreditPurchaseStatus.PAID) {
            return;
        }
        wallet.setBalance(wallet.getBalance() + purchase.getCredits());
        walletRepository.save(wallet);

        CreditTransaction tx = new CreditTransaction();
        tx.setWallet(wallet);
        tx.setType(CreditTransactionType.PURCHASE);
        tx.setAmount(purchase.getCredits());
        tx.setBalanceAfter(wallet.getBalance());
        tx.setReference("Stripe " + purchase.getCreditPackage().getName());
        transactionRepository.save(tx);

        purchase.setStatus(CreditPurchaseStatus.PAID);
        purchase.setPaidAt(Instant.now());
        purchaseRepository.save(purchase);
        analyticsService.record(
                AnalyticsEventType.CREDITS_PURCHASED,
                purchase.getDistributor().getUser().getId(),
                purchase.getId(),
                Map.of(
                        "credits", purchase.getCredits(),
                        "amountCents", purchase.getAmountCents(),
                        "package", purchase.getCreditPackage().getName()
                )
        );
    }

    @Transactional
    public WalletResponse grant(UUID adminUserId, UUID distributorId, int amount, String reason, String ip) {
        if (amount <= 0) {
            throw DomainException.badRequest("La cantidad tiene que ser mayor que cero");
        }
        Distributor distributor = distributorRepository.findById(distributorId)
                .orElseThrow(() -> DomainException.notFound("Distributor not found"));
        CreditWallet wallet = walletRepository.findByDistributorIdForUpdate(distributor.getId())
                .orElseGet(() -> getOrCreate(distributor));
        wallet.setBalance(wallet.getBalance() + amount);
        walletRepository.save(wallet);

        CreditTransaction tx = new CreditTransaction();
        tx.setWallet(wallet);
        tx.setType(CreditTransactionType.GRANT);
        tx.setAmount(amount);
        tx.setBalanceAfter(wallet.getBalance());
        tx.setReference(reason == null || reason.isBlank() ? "Admin grant" : reason.trim());
        transactionRepository.save(tx);
        analyticsService.record(
                AnalyticsEventType.CREDITS_GRANTED,
                adminUserId,
                distributor.getId(),
                Map.of(
                        "amount", amount,
                        "distributorUserId", distributor.getUser().getId().toString(),
                        "reason", tx.getReference(),
                        "ip", ip == null || ip.isBlank() ? "unknown" : ip
                )
        );
        return toWallet(wallet);
    }

    @EventListener
    @Transactional
    public void grantWelcomeCredits(DistributorCreatedEvent event) {
        int amount = appProperties.getCredits().getWelcome();
        if (amount <= 0) {
            return;
        }
        Distributor distributor = event.distributor();
        CreditWallet wallet = getOrCreate(distributor);
        if (transactionRepository.existsByWalletIdAndType(wallet.getId(), CreditTransactionType.GRANT)) {
            return;
        }
        wallet.setBalance(wallet.getBalance() + amount);
        walletRepository.save(wallet);

        CreditTransaction tx = new CreditTransaction();
        tx.setWallet(wallet);
        tx.setType(CreditTransactionType.GRANT);
        tx.setAmount(amount);
        tx.setBalanceAfter(wallet.getBalance());
        tx.setReference("Créditos de bienvenida");
        transactionRepository.save(tx);
        analyticsService.record(
                AnalyticsEventType.CREDITS_GRANTED,
                distributor.getUser().getId(),
                distributor.getId(),
                Map.of("amount", amount, "reason", "welcome")
        );
    }

    @Transactional
    public WalletResponse refundUnlock(Distributor distributor, Match match, int amount, String reason) {
        if (amount <= 0) {
            return toWallet(getOrCreate(distributor));
        }
        CreditWallet wallet = walletRepository.findByDistributorIdForUpdate(distributor.getId())
                .orElseGet(() -> getOrCreate(distributor));
        wallet.setBalance(wallet.getBalance() + amount);
        walletRepository.save(wallet);

        CreditTransaction tx = new CreditTransaction();
        tx.setWallet(wallet);
        tx.setType(CreditTransactionType.REFUND);
        tx.setAmount(amount);
        tx.setBalanceAfter(wallet.getBalance());
        tx.setReference(reason == null || reason.isBlank() ? "Refund" : reason.trim());
        tx.setMatch(match);
        transactionRepository.save(tx);
        analyticsService.record(
                AnalyticsEventType.CREDITS_REFUNDED,
                distributor.getUser().getId(),
                match.getId(),
                Map.of("amount", amount)
        );
        return toWallet(wallet);
    }

    @Transactional
    public int chargePromotion(Distributor distributor, String reference) {
        int cost = appProperties.getAds().getCreditCost();
        CreditWallet wallet = walletRepository.findByDistributorIdForUpdate(distributor.getId())
                .orElseGet(() -> getOrCreate(distributor));
        if (wallet.getBalance() < cost) {
            throw DomainException.unprocessable("INSUFFICIENT_CREDITS", "Not enough credits to publish a showcase");
        }
        wallet.setBalance(wallet.getBalance() - cost);
        walletRepository.save(wallet);

        CreditTransaction tx = new CreditTransaction();
        tx.setWallet(wallet);
        tx.setType(CreditTransactionType.PROMO);
        tx.setAmount(-cost);
        tx.setBalanceAfter(wallet.getBalance());
        tx.setReference(reference == null || reference.isBlank() ? "Showcase" : reference.trim());
        transactionRepository.save(tx);
        return cost;
    }

    private WalletResponse toWallet(CreditWallet wallet) {
        boolean featured = hasLiveShowcase(wallet.getDistributor());
        return new WalletResponse(
                wallet.getBalance(),
                featured ? 0 : appProperties.getCredits().getUnlockCost(),
                appProperties.getAds().getCreditCost(),
                appProperties.getAds().getDurationDays(),
                featured
        );
    }

    private int unlockCostFor(Distributor distributor) {
        return hasLiveShowcase(distributor) ? 0 : appProperties.getCredits().getUnlockCost();
    }

    private boolean hasLiveShowcase(Distributor distributor) {
        return promotionRepository.hasLiveShowcase(distributor.getId(), PromotionStatus.ACTIVE, Instant.now());
    }

    private CreditWallet getOrCreate(Distributor distributor) {
        return walletRepository.findByDistributor(distributor).orElseGet(() -> {
            CreditWallet created = new CreditWallet();
            created.setDistributor(distributor);
            created.setBalance(0);
            return walletRepository.saveAndFlush(created);
        });
    }
}
