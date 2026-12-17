package com.example.lab1.infrastructure.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@ConfigurationProperties(prefix = "app.security")
public record ApiKeyProperties(
        @DefaultValue("X-API-KEY") String apiKeyHeader,
        List<String> apiKeyHashes
) {
    private static final Pattern SHA_256_HEX = Pattern.compile("[0-9a-fA-F]{64}");

    public ApiKeyProperties {
        List<String> configuredHashes = apiKeyHashes == null
                ? List.of()
                : apiKeyHashes.stream().filter(hash -> hash != null && !hash.isBlank()).toList();

        if (configuredHashes.isEmpty()) {
            throw new IllegalArgumentException(
                    "No API key configured: set 'app.security.api-key-hashes' (env var API_KEY_HASHES) "
                            + "to the SHA-256 hex digest of at least one API key.");
        }

        for (int i = 0; i < configuredHashes.size(); i++) {
            if (!SHA_256_HEX.matcher(configuredHashes.get(i)).matches()) {
                throw new IllegalArgumentException(
                        "Entry %d of 'app.security.api-key-hashes' is not a SHA-256 hex digest (64 hex characters). "
                                .formatted(i + 1)
                                + "Configure the digest of the key, never the key itself.");
            }
        }

        apiKeyHashes = configuredHashes.stream().map(hash -> hash.toLowerCase(Locale.ROOT)).toList();
    }
}
