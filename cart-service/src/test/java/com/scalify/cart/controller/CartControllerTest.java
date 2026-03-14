package com.scalify.cart.controller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CartControllerTest {

    @Test
    void shouldReturnEmptyCartBaseline() {
        CartController controller = new CartController();
        CartController.CartResponse response = controller.getCurrentCart(99L);
        assertEquals(99L, response.userId());
        assertEquals(0, response.items().size());
    }
}
