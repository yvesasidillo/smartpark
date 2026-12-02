package com.smartpark.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "smartpark")
public record SmartParkProperties(Auth auth, Jwt jwt, AutoCheckout autoCheckout) {
    public record Auth(String username, String password) {}

    public record Jwt(String secret, long expirationMinutes) {}

    public record AutoCheckout(boolean enabled, long maxMinutes, long intervalMs) {}
}
