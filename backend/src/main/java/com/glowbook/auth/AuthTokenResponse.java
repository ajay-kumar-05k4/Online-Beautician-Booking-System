package com.glowbook.auth;

public record AuthTokenResponse(String accessToken, String refreshToken, String tokenType, long expiresIn) {
}
