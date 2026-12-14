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
        apiKeys = apiKeys == null
                ? List.of()
                : apiKeys.stream().filter(key -> key != null && !key.isBlank()).toList();
    }
}
