package com.platform.leads.dto;

import com.platform.matching.DealOutcome;

/**
 * {@code outcome = null} clears a previous answer.
 */
public record RecordOutcomeRequest(DealOutcome outcome) {
}
