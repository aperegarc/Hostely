package com.platform.auth.dto;

import com.platform.users.User;

public record AuthResponse(String token, UserResponse user, boolean verificationRequired) {

    public static AuthResponse session(String token, User user) {
        return new AuthResponse(token, UserResponse.from(user), false);
    }

    public static AuthResponse pending(User user) {
        return new AuthResponse(null, UserResponse.from(user), true);
    }
}
