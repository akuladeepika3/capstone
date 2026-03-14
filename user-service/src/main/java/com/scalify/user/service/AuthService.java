package com.scalify.user.service;

import com.scalify.common.security.JwtTokenService;
import com.scalify.user.domain.UserAccount;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class AuthService {

    private final UserService userService;
    private final JwtTokenService jwtTokenService;
    private final Duration tokenTtl;

    public AuthService(
            UserService userService,
            JwtTokenService jwtTokenService,
            @Value("${scalify.security.token-ttl-minutes:120}") long tokenTtlMinutes
    ) {
        this.userService = userService;
        this.jwtTokenService = jwtTokenService;
        this.tokenTtl = Duration.ofMinutes(tokenTtlMinutes);
    }

    public AuthResponse register(UserService.RegisterUserRequest request) {
        UserAccount account = userService.register(request);
        return new AuthResponse(account.getId(), account.getEmail(), account.getFullName(), account.getRole(), issueToken(account));
    }

    public AuthResponse login(LoginRequest request) {
        UserAccount account = userService.authenticate(request.email(), request.password());
        return new AuthResponse(account.getId(), account.getEmail(), account.getFullName(), account.getRole(), issueToken(account));
    }

    private String issueToken(UserAccount account) {
        return jwtTokenService.generateToken(account.getId(), account.getEmail(), account.getRole(), tokenTtl);
    }

    public record LoginRequest(String email, String password) {
    }

    public record AuthResponse(Long userId, String email, String fullName, String role, String accessToken) {
    }
}
