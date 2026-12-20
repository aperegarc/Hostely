package com.platform.auth.dto;

import com.platform.users.Role;
import com.platform.users.User;
import com.platform.users.UserStatus;

import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        Role role,
        UserStatus status,
        boolean demo
) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getRole(), user.getStatus(), user.isDemo());
    }
}
