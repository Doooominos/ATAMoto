package com.atamoto.client.dto;

public record AuthResponse(
        String token,
        String tokenType,
        String email,
        String role
) {
}
