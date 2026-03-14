package com.scalify.cart.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/carts")
public class CartController {

    @GetMapping("/me")
    public CartResponse getCurrentCart(@RequestHeader(name = "X-User-Id", required = false) Long userId) {
        return new CartResponse(userId, List.of());
    }

    public record CartResponse(Long userId, List<Object> items) {
    }
}
