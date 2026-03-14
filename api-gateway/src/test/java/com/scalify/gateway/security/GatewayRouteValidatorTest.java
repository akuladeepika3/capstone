package com.scalify.gateway.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GatewayRouteValidatorTest {

    private final GatewayRouteValidator routeValidator = new GatewayRouteValidator();

    @Test
    void shouldAllowPublicAuthEndpoints() {
        assertTrue(routeValidator.isPublic("/"));
        assertTrue(routeValidator.isPublic("/app"));
        assertTrue(routeValidator.isPublic("/api/users/auth/login"));
        assertTrue(routeValidator.isPublic("/api/products/1"));
    }

    @Test
    void shouldProtectOrderEndpoints() {
        assertFalse(routeValidator.isPublic("/api/orders"));
    }
}
