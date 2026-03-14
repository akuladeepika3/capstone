package com.scalify.ui.controller;

import com.scalify.ui.config.UiProperties;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class UiController {

    private final UiProperties uiProperties;

    public UiController(UiProperties uiProperties) {
        this.uiProperties = uiProperties;
    }

    @GetMapping({"/", "/app"})
    public String dashboard(Model model) {
        model.addAttribute("gatewayBaseUrl", uiProperties.gatewayBaseUrl());
        return "index";
    }
}
