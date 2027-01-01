package com.glowbook.auth;

public record RegisterResponse(String userId, String email, String status, String message) {
}
