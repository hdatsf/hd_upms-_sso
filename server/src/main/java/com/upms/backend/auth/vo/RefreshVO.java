package com.upms.backend.auth.vo;

public record RefreshVO(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn) {
}
