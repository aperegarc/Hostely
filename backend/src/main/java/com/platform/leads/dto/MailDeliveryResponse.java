package com.platform.leads.dto;

public record MailDeliveryResponse(
        String sentTo,
        boolean localCapture,
        String inboxUrl
) {
}
