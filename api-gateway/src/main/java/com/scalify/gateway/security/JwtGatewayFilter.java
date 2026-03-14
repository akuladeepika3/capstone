package com.scalify.gateway.security;

import com.scalify.common.security.JwtPrincipal;
import com.scalify.common.security.JwtTokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class JwtGatewayFilter implements GlobalFilter, Ordered {

    private final GatewayRouteValidator routeValidator;
    private final JwtTokenService jwtTokenService;

    public JwtGatewayFilter(
            GatewayRouteValidator routeValidator,
            @Value("${scalify.security.jwt-secret}") String secret
    ) {
        this.routeValidator = routeValidator;
        this.jwtTokenService = new JwtTokenService(secret);
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        if (routeValidator.isPublic(path)) {
            return chain.filter(exchange);
        }

        String authorization = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        try {
            JwtPrincipal principal = jwtTokenService.parseToken(authorization.substring(7));
            ServerHttpRequest request = exchange.getRequest().mutate()
                    .header("X-User-Id", String.valueOf(principal.userId()))
                    .header("X-User-Email", principal.subject())
                    .header("X-User-Role", principal.role())
                    .build();
            return chain.filter(exchange.mutate().request(request).build());
        } catch (IllegalArgumentException exception) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
