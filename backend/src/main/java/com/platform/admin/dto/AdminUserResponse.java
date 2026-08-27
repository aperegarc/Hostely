package com.platform.admin.dto;

import com.platform.distributors.Distributor;
import com.platform.hostelries.Hostelry;
import com.platform.users.Role;
import com.platform.users.User;
import com.platform.users.UserStatus;

import java.time.Instant;
import java.util.UUID;

public record AdminUserResponse(
        UUID id,
        String email,
        Role role,
        UserStatus status,
        Instant createdAt,
        String displayName,
        String city,
        UUID profileId
) {
    public static AdminUserResponse from(User user, Hostelry hostelry, Distributor distributor) {
        String displayName = hostelry != null
                ? hostelry.getTradeName()
                : distributor != null ? distributor.getCompanyName() : "Sin perfil";
        String city = hostelry != null
                ? hostelry.getCity()
                : distributor != null ? distributor.getCity() : null;
        UUID profileId = hostelry != null
                ? hostelry.getId()
                : distributor != null ? distributor.getId() : null;
        return new AdminUserResponse(
                user.getId(),
                user.getEmail(),
                user.getRole(),
                user.getStatus(),
                user.getCreatedAt(),
                displayName,
                city,
                profileId
        );
    }
}
