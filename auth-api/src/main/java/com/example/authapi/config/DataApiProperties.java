package com.example.authapi.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.data-api")
public record DataApiProperties(
        @NotBlank String url,
        @NotBlank String internalToken,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout) {
}
