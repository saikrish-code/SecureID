package com.secureid.dto;

public record TokenResponse(String accessToken, String tokenType, long expiresInSeconds) {
}
