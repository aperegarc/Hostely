package com.platform.credits.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CheckoutRequest(@NotNull UUID packageId) {
}
