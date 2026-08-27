package com.platform.leads.dto;

import java.util.List;
import java.util.UUID;

public record IntroductionSendResult(
        UUID matchId,
        String tradeName,
        String sentTo,
        boolean ok,
        String error
) {
}
