package com.smartcredit.dto.response;

public record AuthResponse(
    String accessToken,
    long expiresIn,
    String scope
) {
}
