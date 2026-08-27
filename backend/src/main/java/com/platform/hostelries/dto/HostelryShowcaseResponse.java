package com.platform.hostelries.dto;

import java.util.List;
import java.util.UUID;

public record HostelryShowcaseResponse(
        String bio,
        boolean hasAvatar,
        boolean hasCover,
        List<UUID> photoIds
) {
}
