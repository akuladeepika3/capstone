package com.scalify.gateway.security;

import org.springframework.stereotype.Component;

@Component
public class GatewayRouteValidator {

    public boolean isPublic(String path) {
        return "/".equals(path)
                || "/app".equals(path)
                || path.startsWith("/app/")
                || path.startsWith("/api/users/auth/login")
                || path.startsWith("/api/users/auth/register")
                || path.startsWith("/api/products")
                || path.startsWith("/actuator");
    }
}
