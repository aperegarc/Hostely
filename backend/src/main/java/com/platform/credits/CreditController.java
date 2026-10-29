package com.platform.credits;

import com.platform.common.security.CurrentUser;
import com.platform.credits.dto.CheckoutRequest;
import com.platform.credits.dto.CheckoutUrlResponse;
import com.platform.credits.dto.CreditPackageResponse;
import com.platform.credits.dto.CreditTransactionResponse;
import com.platform.credits.dto.WalletResponse;
import com.platform.billing.StripeCheckoutService;
import com.platform.leads.dto.PublicOpportunityResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class CreditController {

    private final CreditService creditService;
    private final StripeCheckoutService stripeCheckoutService;
    private final CurrentUser currentUser;

    public CreditController(
            CreditService creditService,
            StripeCheckoutService stripeCheckoutService,
            CurrentUser currentUser
    ) {
        this.creditService = creditService;
        this.stripeCheckoutService = stripeCheckoutService;
        this.currentUser = currentUser;
    }

    @GetMapping("/credits")
    @PreAuthorize("hasRole('DISTRIBUTOR')")
    public WalletResponse wallet() {
        return creditService.getWallet(currentUser.requireUserId());
    }

    @GetMapping("/credits/transactions")
    @PreAuthorize("hasRole('DISTRIBUTOR')")
    public List<CreditTransactionResponse> transactions() {
        return creditService.listTransactions(currentUser.requireUserId());
    }

    @GetMapping("/credits/packages")
    @PreAuthorize("hasRole('DISTRIBUTOR')")
    public List<CreditPackageResponse> packages() {
        return creditService.listPackages();
    }

    @PostMapping("/credits/checkout")
    @PreAuthorize("hasRole('DISTRIBUTOR')")
    public CheckoutUrlResponse checkout(@Valid @RequestBody CheckoutRequest request) {
        return stripeCheckoutService.createCheckout(currentUser.requireUserId(), request.packageId());
    }

    @PostMapping("/leads/{matchId}/unlock")
    @PreAuthorize("hasRole('DISTRIBUTOR')")
    public PublicOpportunityResponse unlock(@PathVariable UUID matchId) {
        return creditService.unlock(currentUser.requireUserId(), matchId);
    }
}
