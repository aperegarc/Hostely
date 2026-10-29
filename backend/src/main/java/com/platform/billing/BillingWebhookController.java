package com.platform.billing;

import com.platform.common.config.AppProperties;
import com.platform.credits.CreditService;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.StripeObject;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/billing")
public class BillingWebhookController {

    private static final Logger log = LoggerFactory.getLogger(BillingWebhookController.class);

    private final AppProperties appProperties;
    private final CreditService creditService;

    public BillingWebhookController(AppProperties appProperties, CreditService creditService) {
        this.appProperties = appProperties;
        this.creditService = creditService;
    }

    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(
            @RequestBody String payload,
            @RequestHeader(value = "Stripe-Signature", required = false) String signature
    ) {
        String secret = appProperties.getStripe().getWebhookSecret();
        if (secret == null || secret.isBlank()) {
            return ResponseEntity.status(503).build();
        }
        if (signature == null || signature.isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        Event event;
        try {
            event = Webhook.constructEvent(payload, signature, secret);
        } catch (SignatureVerificationException ex) {
            return ResponseEntity.badRequest().build();
        }
        if ("checkout.session.completed".equals(event.getType())) {
            Session session = sessionFrom(event);
            if (session != null && session.getId() != null) {
                creditService.fulfillStripePurchase(session.getId());
            }
        }
        return ResponseEntity.ok().build();
    }

    private Session sessionFrom(Event event) {
        StripeObject object = event.getDataObjectDeserializer().getObject().orElse(null);
        if (object instanceof Session session) {
            return session;
        }
        log.warn("Stripe webhook {} did not deserialize to a Checkout Session", event.getId());
        return null;
    }
}
