package com.agrisense.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.jwt")
public record JwtSettings(String secret, @NotBlank String issuer, @Positive long expirationSeconds) {
    @Override
    public String toString() {
        return "JwtSettings[redacted]";
    }
}
