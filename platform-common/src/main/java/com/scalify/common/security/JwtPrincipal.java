package com.scalify.common.security;

import java.time.Instant;

public record JwtPrincipal(
        Long userId,
        String subject,
        String role,
        Instant issuedAt,
        Instant expiresAt
) {
}
