package com.scalify.user.service;

import com.scalify.common.security.JwtPrincipal;
import com.scalify.common.security.JwtTokenService;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class AuthServiceTest {

    @Test
    void shouldGenerateAndParseJwtWithoutMockito() {
        JwtTokenService jwtTokenService = new JwtTokenService("unit-test-secret");

        String token = jwtTokenService.generateToken(1L, "buyer@scalify.com", "CUSTOMER", Duration.ofMinutes(60));
        JwtPrincipal principal = jwtTokenService.parseToken(token);

        assertNotNull(token);
        assertEquals(1L, principal.userId());
        assertEquals("buyer@scalify.com", principal.subject());
        assertEquals("CUSTOMER", principal.role());
    }
}
