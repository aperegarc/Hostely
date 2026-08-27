package com.platform.leads.dto;

import java.util.List;

public record IntroductionBatchResponse(
        int sent,
        int failed,
        boolean catalogAttached,
        String catalogFilename,
        MailDeliveryResponse mail,
        List<IntroductionSendResult> results
) {
}
