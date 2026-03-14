package com.scalify.ui.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "scalify.ui")
public record UiProperties(String gatewayBaseUrl) {
}
