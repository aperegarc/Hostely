package com.platform.distributors;

/**
 * Published inside the transaction that first saves a distributor profile.
 */
public record DistributorCreatedEvent(Distributor distributor) {
}
