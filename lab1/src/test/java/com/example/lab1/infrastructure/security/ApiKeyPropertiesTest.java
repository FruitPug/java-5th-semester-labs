package com.example.lab1.infrastructure.security;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class ApiKeyPropertiesTest {

    @Test
    void nullKeys_ShouldBecomeEmptyList() {
        ApiKeyProperties properties = new ApiKeyProperties("X-API-KEY", null);

        assertThat(properties.apiKeys()).isEmpty();
    }

    @Test
    void blankAndNullKeys_ShouldBeDropped() {
        ApiKeyProperties properties = new ApiKeyProperties("X-API-KEY", Arrays.asList("first", " ", "", null, "second"));

        assertThat(properties.apiKeys()).containsExactly("first", "second");
        assertThat(properties.apiKeyHeader()).isEqualTo("X-API-KEY");
    }
}
