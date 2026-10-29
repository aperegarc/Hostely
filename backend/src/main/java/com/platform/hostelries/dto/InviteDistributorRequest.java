package com.platform.hostelries.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.Locale;

public record InviteDistributorRequest(@Email @NotBlank String email) {
    public InviteDistributorRequest {
        if (email != null) {
            email = email.trim().toLowerCase(Locale.ROOT);
        }
    }
}
