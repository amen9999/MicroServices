package com.library.gateway.auth;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}
