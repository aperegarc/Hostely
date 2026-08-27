package com.platform.matching;

import java.util.UUID;

public record MatchCandidate(UUID needId, UUID distributorId, UUID coverageAreaId) {
}
