package com.example.lab1.infrastructure.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.List;

@ConfigurationProperties(prefix = "app.security")
public record ApiKeyProperties(
        @DefaultValue("X-API-KEY") String apiKeyHeader,
        List<String> apiKeys
) {
    public ApiKeyProperties {
        List<String> configuredKeys = apiKeys == null
                ? List.of()
                : apiKeys.stream().filter(key -> key != null && !key.isBlank()).toList();

        if (configuredKeys.isEmpty()) {
            throw new IllegalArgumentException(
                    "No API key configured: set 'app.security.api-keys' (env var API_KEYS) to at least one non-blank key.");
        }

        apiKeys = configuredKeys;
    }
}
