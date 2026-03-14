package com.scalify.ui.controller;

import com.scalify.ui.config.UiProperties;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ConcurrentModel;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UiControllerTest {

    @Test
    void shouldRenderDashboardView() {
        UiController controller = new UiController(new UiProperties("http://localhost:8080"));
        ConcurrentModel model = new ConcurrentModel();
        String view = controller.dashboard(model);
        assertEquals("index", view);
        assertEquals("http://localhost:8080", model.getAttribute("gatewayBaseUrl"));
    }
}
