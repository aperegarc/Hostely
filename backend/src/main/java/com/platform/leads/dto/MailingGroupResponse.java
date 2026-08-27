package com.platform.leads.dto;

import java.util.List;
import java.util.UUID;

public record MailingGroupResponse(
        UUID id,
        String name,
        int memberCount,
        List<ConnectedClientResponse> members
) {
}
