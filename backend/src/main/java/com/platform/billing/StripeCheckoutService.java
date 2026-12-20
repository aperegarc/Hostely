package com.platform.billing;

import com.platform.common.api.DomainException;
import com.platform.common.config.AppProperties;
import com.platform.credits.CreditPackage;
import com.platform.credits.CreditPackageRepository;
import com.platform.credits.CreditPurchase;
import com.platform.credits.CreditPurchaseRepository;
import com.platform.credits.CreditPurchaseStatus;
import com.platform.credits.dto.CheckoutUrlResponse;
import com.platform.distributors.Distributor;
import com.platform.distributors.DistributorService;
import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class StripeCheckoutService {

    private final AppProperties appProperties;
    private final DistributorService distributorService;
    private final CreditPackageRepository packageRepository;
    private final CreditPurchaseRepository purchaseRepository;

    public StripeCheckoutService(
            AppProperties appProperties,
            DistributorService distributorService,
            CreditPackageRepository packageRepository,
            CreditPurchaseRepository purchaseRepository
    ) {
        this.appProperties = appProperties;
        this.distributorService = distributorService;
        this.packageRepository = packageRepository;
        this.purchaseRepository = purchaseRepository;
    }

    @Transactional
    public CheckoutUrlResponse createCheckout(UUID userId, UUID packageId) {
        if (!appProperties.getStripe().isConfigured()) {
            throw DomainException.unprocessable(
                    "STRIPE_NOT_CONFIGURED",
                    "La compra con tarjeta todavía no está activa. Pide créditos al equipo de Hostely."
            );
        }
        Distributor distributor = distributorService.requireMine(userId);
        CreditPackage pack = packageRepository.findById(packageId)
                .filter(CreditPackage::isActive)
                .orElseThrow(() -> DomainException.notFound("Credit package not found"));
        if (pack.getPriceCents() <= 0) {
            throw DomainException.unprocessable(
                    "CHECKOUT_UNAVAILABLE",
                    "This pack cannot be purchased online"
            );
        }
        try {
            SessionCreateParams params = SessionCreateParams.builder()
                    .setMode(SessionCreateParams.Mode.PAYMENT)
                    .setSuccessUrl(publicUrl() + "/app/credits?paid=1")
                    .setCancelUrl(publicUrl() + "/app/credits?canceled=1")
                    .setCustomerEmail(distributor.getUser().getEmail())
                    .setClientReferenceId(distributor.getId().toString())
                    .putMetadata("distributorId", distributor.getId().toString())
                    .putMetadata("packageId", pack.getId().toString())
                    .putMetadata("credits", Integer.toString(pack.getCredits()))
                    // Spanish B2B invoice: Stripe e-mails a numbered invoice with the buyer's CIF and address.
                    .setInvoiceCreation(SessionCreateParams.InvoiceCreation.builder().setEnabled(true).build())
                    .setTaxIdCollection(SessionCreateParams.TaxIdCollection.builder().setEnabled(true).build())
                    .setBillingAddressCollection(SessionCreateParams.BillingAddressCollection.REQUIRED)
                    .setLocale(SessionCreateParams.Locale.ES)
                    .addLineItem(lineItem(pack))
                    .build();
            Session session = client().checkout().sessions().create(params);
            if (session.getUrl() == null || session.getUrl().isBlank()) {
                throw DomainException.serviceUnavailable("STRIPE_ERROR", "Stripe did not return a checkout URL");
            }
            CreditPurchase purchase = new CreditPurchase();
            purchase.setDistributor(distributor);
            purchase.setCreditPackage(pack);
            purchase.setStripeSessionId(session.getId());
            purchase.setStatus(CreditPurchaseStatus.PENDING);
            purchase.setCredits(pack.getCredits());
            purchase.setAmountCents(pack.getPriceCents());
            purchaseRepository.save(purchase);
            return new CheckoutUrlResponse(session.getUrl());
        } catch (StripeException ex) {
            throw DomainException.serviceUnavailable("STRIPE_ERROR", "Could not start Stripe Checkout");
        }
    }

    private StripeClient client() {
        return new StripeClient(appProperties.getStripe().getSecretKey());
    }

    private String publicUrl() {
        String url = appProperties.getSecurity().getPublicUrl();
        if (url == null || url.isBlank()) {
            return "http://localhost:5173";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private SessionCreateParams.LineItem lineItem(CreditPackage pack) {
        SessionCreateParams.LineItem.Builder item = SessionCreateParams.LineItem.builder()
                .setQuantity(1L)
                .setPriceData(
                        SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency("eur")
                                .setUnitAmount((long) pack.getPriceCents())
                                .setProductData(
                                        SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                                .setName("Hostely " + pack.getName())
                                                .setDescription(pack.getCredits() + " créditos")
                                                .build()
                                )
                                .build()
                );
        String taxRateId = appProperties.getStripe().getTaxRateId();
        if (taxRateId != null && !taxRateId.isBlank()) {
            item.addTaxRate(taxRateId);
        }
        return item.build();
    }
}
